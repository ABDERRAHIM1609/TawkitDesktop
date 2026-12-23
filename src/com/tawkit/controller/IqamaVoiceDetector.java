package com.tawkit.controller;

import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;
import javax.swing.SwingUtilities;

/**
 * Détecteur vocal intelligent de l'Iqama (Traitement du signal en Java pur).
 *
 * Pipeline en 4 étapes sur chaque tranche audio de 100 ms :
 *  1. Décodage 16 bits & centrage du signal (suppression du biais DC du micro).
 *  2. Filtrage fréquentiel "Voix Humaine" (passe-bande 300 Hz - 3400 Hz) +
 *     vérification du taux de passage par zéro (ZCR) et de la continuité sur 4 x 25 ms
 *     pour rejeter les bruits parasites (coups sur le bureau, claquements, portes, souffles).
 *  3. Calibrage automatique du bruit ambiant de la salle (Noise Floor dynamique).
 *  4. Score progressif de confirmation (0 % -> 100 %, soit ~2 s de voix soutenue)
 *     tolérant les respirations naturelles entre les paroles de l'Iqama.
 */
public class IqamaVoiceDetector {

    /**
     * État instantané de l'analyse sonore (affiché sur l'écran noir et dans l'administration).
     */
    public enum SignalState {
        SILENCE,        // Calme ou simple bruit de fond ambiant
        NOISE_IGNORED,  // Son fort mais rejeté (choc bref, basse fréquence, souffle...)
        VOICE_DETECTED  // Voix humaine reconnue dans la bande 300 - 3400 Hz
    }

    // Score à atteindre pour confirmer l'Iqama (+100 par tranche vocale de 100 ms => ~2,0 secondes de voix)
    private static final int SCORE_REQUIS = 2000;

    // Fréquences de coupure de la bande vocale humaine (en Hertz)
    private static final double FREQ_COUPE_BASSE = 300.0;   // élimine chocs, pas, portes, clim
    private static final double FREQ_COUPE_HAUTE = 3400.0;  // élimine sifflements et souffles aigus

    // Durée d'affichage du message "Bruit ignoré" à l'écran pour qu'il soit bien lisible (en ms)
    private static final long DUREE_AFFICHAGE_BRUIT_MS = 900L;

    private static final float[] FREQUENCES_ESSAI = { 16000f, 44100f, 48000f, 8000f };

    // Variables "volatile" : partagées entre le thread d'écoute micro et le thread graphique Swing
    private volatile boolean listening = false;
    private volatile int lastRms = 0;               // niveau RMS filtré (voix humaine)
    private volatile int lastRawRms = 0;            // niveau RMS brut (toutes fréquences)
    private volatile double ambientRms = 120.0;     // estimation continue du bruit ambiant de la salle
    private volatile int confirmationPercent = 0;   // progression de la confirmation (0 à 100 %)
    private volatile SignalState lastSignalState = SignalState.SILENCE;
    private volatile long lastNoiseIgnoredTimeMs = 0L;
    private volatile TargetDataLine line;

    private volatile int threshold = 1200;          // seuil minimal réglé dans l'administration
    private volatile String preferredMixerName = ""; // nom du micro choisi ("" = micro par défaut)
    private Runnable onIqamaDetected;

    // Mémoire interne du filtre passe-bande entre deux tranches consécutives de 100 ms
    private double filtrePrevX = 0.0;
    private double filtrePrevHp = 0.0;
    private double filtrePrevLp = 0.0;
    private int scoreCourant = 0;

    public void setThreshold(int threshold) {
        this.threshold = Math.max(200, threshold);
    }

    public int getThreshold() {
        return threshold;
    }

    public void setPreferredMixerName(String mixerName) {
        this.preferredMixerName = (mixerName != null) ? mixerName.trim() : "";
    }

    public String getPreferredMixerName() {
        return preferredMixerName;
    }

    /**
     * Niveau sonore filtré dans la bande de la voix humaine (300 - 3400 Hz).
     */
    public int getLastRms() {
        return lastRms;
    }

    /**
     * Niveau sonore brut avant filtrage (toutes fréquences).
     */
    public int getLastRawRms() {
        return lastRawRms;
    }

    /**
     * Niveau estimé du bruit de fond ambiant de la mosquée.
     */
    public int getAmbientRms() {
        return (int) Math.round(ambientRms);
    }

    /**
     * Seuil dynamique réel : s'adapte automatiquement si la salle devient bruyante,
     * sans jamais descendre sous le seuil minimal choisi par l'administrateur.
     */
    public int getEffectiveThreshold() {
        int seuilBruitAmbiant = (int) Math.round(ambientRms * 2.4 + 150.0);
        return Math.max(threshold, seuilBruitAmbiant);
    }

    /**
     * Pourcentage de confirmation de l'Iqama (0 à 100 %).
     */
    public int getConfirmationPercent() {
        return confirmationPercent;
    }

    /**
     * État du signal à afficher à l'écran (maintient l'indication "Bruit ignoré" ~0,9 s pour la lisibilité).
     */
    public SignalState getDisplaySignalState() {
        SignalState etat = lastSignalState;
        if (etat == SignalState.VOICE_DETECTED) {
            return SignalState.VOICE_DETECTED;
        }
        if (System.currentTimeMillis() - lastNoiseIgnoredTimeMs < DUREE_AFFICHAGE_BRUIT_MS) {
            return SignalState.NOISE_IGNORED;
        }
        return SignalState.SILENCE;
    }

    public boolean isListening() {
        return listening;
    }

    /**
     * Liste les noms de tous les microphones disponibles sur l'ordinateur.
     */
    public static List<String> getAvailableMicrophones() {
        List<String> micros = new ArrayList<>();
        for (Mixer.Info infoMixer : AudioSystem.getMixerInfo()) {
            Mixer mixer = AudioSystem.getMixer(infoMixer);
            for (float freq : FREQUENCES_ESSAI) {
                AudioFormat essai = new AudioFormat(freq, 16, 1, true, false);
                DataLine.Info infoLigne = new DataLine.Info(TargetDataLine.class, essai);
                if (mixer.isLineSupported(infoLigne)) {
                    micros.add(infoMixer.getName());
                    break;
                }
            }
        }
        return micros;
    }

    /**
     * Démarre l'écoute du microphone dans un thread d'arrière-plan.
     * @param onIqamaDetected action exécutée quand l'Iqama est confirmée à 100 %
     *                        (si null : mode "Test continu" dans la fenêtre d'administration)
     */
    public void startListening(Runnable onIqamaDetected) {
        if (listening) {
            return;
        }
        this.onIqamaDetected = onIqamaDetected;
        reinitialiserEtatAnalyse();
        listening = true;

        Thread thread = new Thread(() -> captureLoop(), "Tawkit-IqamaVoiceDetector");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Arrête l'écoute et libère le microphone.
     */
    public void stopListening() {
        listening = false;
        fermerLigne();
        confirmationPercent = 0;
        lastSignalState = SignalState.SILENCE;
    }

    public void reinitialiserEtatAnalyse() {
        filtrePrevX = 0.0;
        filtrePrevHp = 0.0;
        filtrePrevLp = 0.0;
        scoreCourant = 0;
        ambientRms = 120.0;
        lastRms = 0;
        lastRawRms = 0;
        confirmationPercent = 0;
        lastSignalState = SignalState.SILENCE;
        lastNoiseIgnoredTimeMs = 0L;
    }

    private void fermerLigne() {
        TargetDataLine ligne = line;
        line = null;
        if (ligne != null) {
            try {
                ligne.stop();
            } catch (Exception ignored) {
            }
            try {
                ligne.close();
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * Ouvre le microphone choisi (ou le microphone par défaut du système en secours).
     */
    private TargetDataLine ouvrirMicrophone(AudioFormat[] formatRetenu) throws Exception {
        // 1. Si un microphone précis a été choisi dans l'administration, on essaie de l'ouvrir
        String nomChoisi = preferredMixerName;
        if (nomChoisi != null && !nomChoisi.isEmpty()) {
            for (Mixer.Info infoMixer : AudioSystem.getMixerInfo()) {
                if (infoMixer.getName().equalsIgnoreCase(nomChoisi)) {
                    Mixer mixer = AudioSystem.getMixer(infoMixer);
                    for (float freq : FREQUENCES_ESSAI) {
                        AudioFormat essai = new AudioFormat(freq, 16, 1, true, false);
                        DataLine.Info infoLigne = new DataLine.Info(TargetDataLine.class, essai);
                        if (mixer.isLineSupported(infoLigne)) {
                            formatRetenu[0] = essai;
                            return (TargetDataLine) mixer.getLine(infoLigne);
                        }
                    }
                }
            }
        }

        // 2. Sinon (ou si le micro choisi a été débranché), on prend le micro par défaut du système
        for (float freq : FREQUENCES_ESSAI) {
            AudioFormat essai = new AudioFormat(freq, 16, 1, true, false);
            DataLine.Info infoLigne = new DataLine.Info(TargetDataLine.class, essai);
            if (AudioSystem.isLineSupported(infoLigne)) {
                formatRetenu[0] = essai;
                return (TargetDataLine) AudioSystem.getLine(infoLigne);
            }
        }
        return null;
    }

    /**
     * Boucle principale de capture audio par tranches de 100 ms.
     */
    private void captureLoop() {
        AudioFormat[] formatHolder = new AudioFormat[1];
        try {
            TargetDataLine ligne = ouvrirMicrophone(formatHolder);
            AudioFormat format = formatHolder[0];
            if (ligne == null || format == null) {
                System.err.println("[IqamaVoiceDetector] Aucun microphone disponible sur ce système.");
                listening = false;
                return;
            }

            float sampleRate = format.getSampleRate();
            int echantillonsParTranche = (int) (sampleRate / 10); // 100 ms d'audio
            byte[] tamponOctets = new byte[echantillonsParTranche * 2]; // 2 octets par échantillon (16 bits)

            ligne.open(format, tamponOctets.length * 4);
            ligne.start();
            line = ligne;

            while (listening) {
                int octetsLus = ligne.read(tamponOctets, 0, tamponOctets.length);
                if (octetsLus < 4) {
                    continue;
                }

                // Exécute les 4 étapes du traitement du signal sur cette tranche de 100 ms
                traiterTrancheAudio(tamponOctets, octetsLus, sampleRate);

                // Vérifie si le score de confirmation a atteint 100 %
                if (scoreCourant >= SCORE_REQUIS && onIqamaDetected != null) {
                    System.out.println("[IqamaVoiceDetector] Iqama confirmée ! (RMS vocal=" + lastRms
                            + ", bruit ambiant=" + getAmbientRms() + ")");
                    listening = false;
                    SwingUtilities.invokeLater(onIqamaDetected);
                }
            }
        } catch (Exception e) {
            if (listening) {
                System.err.println("[IqamaVoiceDetector] Microphone inaccessible : " + e.getMessage());
            }
        } finally {
            fermerLigne();
            listening = false;
        }
    }

    /**
     * Analyse une tranche audio de 100 ms à travers les 4 étapes du pipeline DSP.
     * (Méthode publique pour pouvoir également la valider dans les tests unitaires.)
     */
    public SignalState traiterTrancheAudio(byte[] octets, int nombreOctets, float frequenceEchantillonnage) {
        int n = nombreOctets / 2;
        if (n <= 0) {
            return SignalState.SILENCE;
        }

        // --- ÉTAPE 1 : Décodage 16 bits & suppression de la composante continue (offset DC) ---
        double[] bruts = new double[n];
        double somme = 0.0;
        for (int i = 0; i < n; i++) {
            int faible = octets[2 * i] & 0xFF;
            int fort = octets[2 * i + 1];
            short echantillon = (short) ((fort << 8) | faible);
            bruts[i] = echantillon;
            somme += echantillon;
        }
        double moyenneDc = somme / n;

        double sommeCarresBruts = 0.0;
        for (int i = 0; i < n; i++) {
            bruts[i] -= moyenneDc;
            sommeCarresBruts += bruts[i] * bruts[i];
        }
        int rmsBrut = (int) Math.sqrt(sommeCarresBruts / n);

        // --- ÉTAPE 2 : Filtre passe-bande Voix Humaine (300 Hz - 3400 Hz) & analyse temporelle ---
        // Coefficients RC discrets classiques : passe-haut (300 Hz) puis passe-bas (3400 Hz)
        double dt = 1.0 / frequenceEchantillonnage;
        double rcHaut = 1.0 / (2.0 * Math.PI * FREQ_COUPE_BASSE);
        double alphaHaut = rcHaut / (rcHaut + dt);

        double rcBas = 1.0 / (2.0 * Math.PI * FREQ_COUPE_HAUTE);
        double alphaBas = dt / (rcBas + dt);

        double sommeCarresVoix = 0.0;
        int passagesParZero = 0;

        // Découpage en 4 sous-fenêtres de 25 ms pour distinguer une syllabe vocale d'un choc bref
        int tailleSousFenetre = Math.max(1, n / 4);
        double[] energieSousFenetre = new double[4];
        int[] compteSousFenetre = new int[4];

        double prevX = filtrePrevX;
        double prevHp = filtrePrevHp;
        double prevLp = filtrePrevLp;

        for (int i = 0; i < n; i++) {
            double x = bruts[i];
            // 1) Passe-haut 300 Hz : élimine coups sur la table, portes, climatisation
            double hp = alphaHaut * (prevHp + x - prevX);
            // 2) Passe-bas 3400 Hz : élimine souffles et sifflements aigus
            double voix = prevLp + alphaBas * (hp - prevLp);

            if (i > 0 && ((voix >= 0 && prevLp < 0) || (voix < 0 && prevLp >= 0))) {
                passagesParZero++;
            }

            prevX = x;
            prevHp = hp;
            prevLp = voix;

            double carre = voix * voix;
            sommeCarresVoix += carre;

            int indexSousFenetre = Math.min(3, i / tailleSousFenetre);
            energieSousFenetre[indexSousFenetre] += carre;
            compteSousFenetre[indexSousFenetre]++;
        }

        filtrePrevX = prevX;
        filtrePrevHp = prevHp;
        filtrePrevLp = prevLp;

        int rmsVoix = (int) Math.sqrt(sommeCarresVoix / n);
        lastRawRms = rmsBrut;
        lastRms = rmsVoix;

        // Fréquence moyenne d'oscillation (Zero-Crossing Rate converti en Hz)
        double dureeTrancheSec = n / (double) frequenceEchantillonnage;
        double zcrHz = passagesParZero / (2.0 * dureeTrancheSec);

        // --- ÉTAPE 3 : Seuil dynamique adapté au bruit ambiant de la salle ---
        int seuilDynamique = getEffectiveThreshold();

        // Comptage des sous-fenêtres de 25 ms réellement actives (continuité d'une syllabe parlée)
        int sousFenetresActives = 0;
        double seuilSousFenetre = seuilDynamique * 0.55;
        for (int q = 0; q < 4; q++) {
            if (compteSousFenetre[q] > 0) {
                double rmsQuart = Math.sqrt(energieSousFenetre[q] / compteSousFenetre[q]);
                if (rmsQuart >= seuilSousFenetre) {
                    sousFenetresActives++;
                }
            }
        }

        // --- ÉTAPE 4 : Classification (Voix humaine vs Bruit parasite vs Calme) & Score ---
        boolean niveauVoixFort = (rmsVoix >= seuilDynamique);
        boolean niveauBrutFort = (rmsBrut >= seuilDynamique);

        // Les 3 signatures physiques d'une voix humaine récitant l'Iqama :
        boolean energieDansBandeVocale = (rmsVoix >= rmsBrut * 0.40);     // pas un choc grave sourd
        boolean frequenceOscillationVocale = (zcrHz >= 70.0 && zcrHz <= 2900.0); // ni bourdonnement ni souffle pur
        boolean syllabeSoutenue = (sousFenetresActives >= 3);             // dure au moins 75 ms (pas un clap/choc bref)

        SignalState nouvelEtat;
        if (niveauVoixFort && energieDansBandeVocale && frequenceOscillationVocale && syllabeSoutenue) {
            // Voix humaine confirmée sur cette tranche : le score progresse
            nouvelEtat = SignalState.VOICE_DETECTED;
            scoreCourant = Math.min(SCORE_REQUIS, scoreCourant + 100);
        } else if (niveauBrutFort || niveauVoixFort) {
            // Son fort mais rejeté par l'un des critères (ex: coup sur la table, claquement de mains)
            nouvelEtat = SignalState.NOISE_IGNORED;
            lastNoiseIgnoredTimeMs = System.currentTimeMillis();
            scoreCourant = Math.max(0, scoreCourant - 50);
        } else {
            // Calme (ou courte respiration du muezzin entre deux phrases)
            nouvelEtat = SignalState.SILENCE;
            scoreCourant = Math.max(0, scoreCourant - 30);

            // Mise à jour douce du bruit ambiant uniquement pendant les moments calmes
            if (rmsVoix < ambientRms) {
                ambientRms = 0.90 * ambientRms + 0.10 * rmsVoix;
            } else {
                ambientRms = Math.min(threshold * 1.5, 0.98 * ambientRms + 0.02 * rmsVoix);
            }
        }

        lastSignalState = nouvelEtat;
        confirmationPercent = Math.min(100, (scoreCourant * 100) / SCORE_REQUIS);
        return nouvelEtat;
    }
}
