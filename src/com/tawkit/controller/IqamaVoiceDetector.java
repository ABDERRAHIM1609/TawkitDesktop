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
 *  2. Filtrage fréquentiel "Voix Humaine" (200 Hz - 3400 Hz) + Anti-Choc + Anti-Chuchotement :
 *     - Séparation entre l'énergie des cordes vocales (200 - 1150 Hz) et le souffle aigu (1150 - 3400 Hz).
 *     - Mesure de la périodicité des cordes vocales par autocorrélation (80 - 450 Hz) :
 *       une vraie voix parlée/chantée est périodique, tandis qu'un chuchotement ou un souffle
 *       est un flux d'air aléatoire non périodique (immédiatement ignoré).
 *     - Continuité sur 4 sous-fenêtres de 25 ms pour ignorer les coups sur la table et claquements.
 *  3. Calibrage automatique du bruit ambiant de la salle (Noise Floor dynamique).
 *  4. Score progressif de confirmation (0 % -> 100 %, soit ~2 s de voix haute soutenue)
 *     tolérant les respirations naturelles entre les paroles de l'Iqama.
 */
public class IqamaVoiceDetector {

    /**
     * État instantané de l'analyse sonore (affiché sur l'écran noir et dans l'administration).
     */
    public enum SignalState {
        SILENCE,        // Calme ou simple bruit de fond ambiant
        NOISE_IGNORED,  // Son rejeté (chuchotement, souffle, choc bref, basse fréquence...)
        VOICE_DETECTED  // Voix humaine à haute voix (vibration périodique des cordes vocales)
    }

    // Score à atteindre pour confirmer l'Iqama (+100 par tranche vocale de 100 ms => ~1,6 s de voyelles voisées)
    private static final int SCORE_REQUIS = 1600;

    // Tolérance pour les consonnes sourdes à l'intérieur d'un mot (5 x 100 ms = 0,5 s)
    private static final int TRANCHES_TOLERANCE_CONSONNE = 5;

    // Fréquences de coupure du filtre vocal (en Hertz)
    private static final double FREQ_COUPE_BASSE = 200.0;   // élimine chocs sourds, portes, clim, vent grave
    private static final double FREQ_COUPE_CORDES = 1150.0; // bande principale des voyelles / cordes vocales
    private static final double FREQ_COUPE_HAUTE = 3400.0;  // limite haute de la voix humaine

    // Seuil de périodicité (autocorrélation normalisée entre 0 et 1) prouvant que les cordes vocales vibrent
    private static final double PERIODICITE_MIN_CORDES_VOCALES = 0.45;

    // Durée d'affichage du message "Chuchotement / bruit ignoré" à l'écran (en ms)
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

    private volatile int threshold = 2500;          // seuil minimal (2500 par défaut : exige une voix claire)
    private volatile int pauseHoldTranches = 25;    // maintien pendant pause (25 x 100 ms = 2,5 s par défaut)
    private volatile String preferredMixerName = ""; // nom du micro choisi ("" = micro par défaut)
    private Runnable onIqamaDetected;

    // Mémoire interne des filtres entre deux tranches consécutives de 100 ms
    private double filtrePrevX = 0.0;
    private double filtrePrevHp = 0.0;
    private double filtrePrevLpVoix = 0.0;
    private double filtrePrevLpCordes = 0.0;
    private int scoreCourant = 0;
    private int tranchesDepuisDerniereVoix = 1000;

    public void setThreshold(int threshold) {
        this.threshold = Math.max(200, threshold);
    }

    public int getThreshold() {
        return threshold;
    }

    /**
     * Durée maximale de pause/silence (en millisecondes) tolérée entre deux phrases de l'Iqama
     * sans faire redescendre le pourcentage (2500 ms = 2,5 s par défaut).
     */
    public void setPauseHoldMillis(int millis) {
        this.pauseHoldTranches = Math.max(0, Math.min(150, Math.round(millis / 100.0f)));
    }

    public int getPauseHoldMillis() {
        return pauseHoldTranches * 100;
    }

    public void setPreferredMixerName(String mixerName) {
        this.preferredMixerName = (mixerName != null) ? mixerName.trim() : "";
    }

    public String getPreferredMixerName() {
        return preferredMixerName;
    }

    /**
     * Niveau sonore filtré dans la bande de la voix humaine (200 - 3400 Hz).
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
        filtrePrevLpVoix = 0.0;
        filtrePrevLpCordes = 0.0;
        scoreCourant = 0;
        tranchesDepuisDerniereVoix = 1000;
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
            byte[] tamponOctets = new byte[echantillonsParTranche * 2];

            ligne.open(format, tamponOctets.length * 4);
            ligne.start();
            line = ligne;

            while (listening) {
                int octetsLus = ligne.read(tamponOctets, 0, tamponOctets.length);
                if (octetsLus < 4) {
                    continue;
                }

                traiterTrancheAudio(tamponOctets, octetsLus, sampleRate);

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

        // --- ÉTAPE 2 : Filtrage fréquentiel (Cordes vocales vs Souffle/Chuchotement) ---
        double dt = 1.0 / frequenceEchantillonnage;
        double rcHaut = 1.0 / (2.0 * Math.PI * FREQ_COUPE_BASSE);
        double alphaHaut = rcHaut / (rcHaut + dt);

        double rcBasVoix = 1.0 / (2.0 * Math.PI * FREQ_COUPE_HAUTE);
        double alphaBasVoix = dt / (rcBasVoix + dt);

        double rcBasCordes = 1.0 / (2.0 * Math.PI * FREQ_COUPE_CORDES);
        double alphaBasCordes = dt / (rcBasCordes + dt);

        double[] signalVoix = new double[n];
        double sommeCarresVoix = 0.0;
        double sommeCarresCordes = 0.0;
        double sommeCarresSouffle = 0.0;
        int passagesParZero = 0;

        int tailleSousFenetre = Math.max(1, n / 4);
        double[] energieSousFenetre = new double[4];
        int[] compteSousFenetre = new int[4];

        double prevX = filtrePrevX;
        double prevHp = filtrePrevHp;
        double prevLpVoix = filtrePrevLpVoix;
        double prevLpCordes = filtrePrevLpCordes;

        for (int i = 0; i < n; i++) {
            double x = bruts[i];
            // 1) Passe-haut 200 Hz : élimine chocs sourds, portes, pas, vent direct sur le micro
            double hp = alphaHaut * (prevHp + x - prevX);
            // 2) Bande vocale complète (200 - 3400 Hz)
            double voix = prevLpVoix + alphaBasVoix * (hp - prevLpVoix);
            // 3) Sous-bande des cordes vocales / voyelles (200 - 1150 Hz)
            double cordes = prevLpCordes + alphaBasCordes * (hp - prevLpCordes);
            // 4) Sous-bande aiguë de souffle / friction / chuchotement (1150 - 3400 Hz)
            double souffle = voix - cordes;

            if (i > 0 && ((voix >= 0 && prevLpVoix < 0) || (voix < 0 && prevLpVoix >= 0))) {
                passagesParZero++;
            }

            prevX = x;
            prevHp = hp;
            prevLpVoix = voix;
            prevLpCordes = cordes;

            signalVoix[i] = voix;
            double carreVoix = voix * voix;
            sommeCarresVoix += carreVoix;
            sommeCarresCordes += cordes * cordes;
            sommeCarresSouffle += souffle * souffle;

            int indexSousFenetre = Math.min(3, i / tailleSousFenetre);
            energieSousFenetre[indexSousFenetre] += carreVoix;
            compteSousFenetre[indexSousFenetre]++;
        }

        filtrePrevX = prevX;
        filtrePrevHp = prevHp;
        filtrePrevLpVoix = prevLpVoix;
        filtrePrevLpCordes = prevLpCordes;

        int rmsVoix = (int) Math.sqrt(sommeCarresVoix / n);
        double rmsCordes = Math.sqrt(sommeCarresCordes / n);
        double rmsSouffle = Math.sqrt(sommeCarresSouffle / n);
        lastRawRms = rmsBrut;
        lastRms = rmsVoix;

        double dureeTrancheSec = n / (double) frequenceEchantillonnage;
        double zcrHz = passagesParZero / (2.0 * dureeTrancheSec);

        // --- ÉTAPE 3 : Seuil dynamique adapté au bruit ambiant de la salle ---
        int seuilDynamique = getEffectiveThreshold();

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

        // --- ÉTAPE 4 : Classification (Voix haute vs Chuchotement / Bruit vs Calme) ---
        boolean niveauVoixFort = (rmsVoix >= seuilDynamique);
        boolean niveauBrutFort = (rmsBrut >= seuilDynamique);
        // Un chuchotement peut être un peu plus faible que le seuil mais quand même audible (> 45 % du seuil)
        boolean activiteAudible = (rmsBrut >= seuilDynamique * 0.45) || (rmsVoix >= seuilDynamique * 0.45);

        boolean estVraieVoixParlee = false;
        if (niveauVoixFort) {
            boolean energieDansBandeVocale = (rmsVoix >= rmsBrut * 0.45);
            boolean voyellesDominentSouffle = (rmsCordes >= rmsSouffle * 0.75);
            boolean oscillationVocale = (zcrHz >= 75.0 && zcrHz <= 1650.0);
            boolean syllabeSoutenue = (sousFenetresActives >= 3);

            if (energieDansBandeVocale && voyellesDominentSouffle && oscillationVocale && syllabeSoutenue) {
                // Vérification finale anti-chuchotement : les cordes vocales vibrent-elles périodiquement ?
                double periodicite = calculerPeriodiciteCordesVocales(signalVoix, n, frequenceEchantillonnage);
                estVraieVoixParlee = (periodicite >= PERIODICITE_MIN_CORDES_VOCALES);
            }
        }

        SignalState nouvelEtat;
        if (estVraieVoixParlee) {
            // Vraie voix humaine à haute voix (cordes vocales actives) : le score monte
            nouvelEtat = SignalState.VOICE_DETECTED;
            scoreCourant = Math.min(SCORE_REQUIS, scoreCourant + 100);
            tranchesDepuisDerniereVoix = 0;
        } else {
            tranchesDepuisDerniereVoix++;
            boolean dansPauseIqama = (scoreCourant > 0 && tranchesDepuisDerniereVoix <= pauseHoldTranches);
            boolean finDeMotOuConsonne = (scoreCourant > 0 && tranchesDepuisDerniereVoix <= TRANCHES_TOLERANCE_CONSONNE);

            if (!finDeMotOuConsonne && (niveauBrutFort || niveauVoixFort || (activiteAudible && rmsSouffle > rmsCordes * 1.15))) {
                // Son rejeté : chuchotement, prise d'air bruyante ou choc sur la table
                nouvelEtat = SignalState.NOISE_IGNORED;
                if (!dansPauseIqama) {
                    lastNoiseIgnoredTimeMs = System.currentTimeMillis();
                    scoreCourant = Math.max(0, scoreCourant - 50);
                }
            } else {
                // Silence : si c'est la pause naturelle entre deux phrases de l'Iqama (<= 2,5 s),
                // on CONSERVE le pourcentage acquis sans le faire baisser !
                // Si le silence dépasse 2,5 s (mot isolé hors Iqama), le score redescend vers 0 %.
                nouvelEtat = SignalState.SILENCE;
                if (!dansPauseIqama) {
                    scoreCourant = Math.max(0, scoreCourant - 40);
                }

                if (!finDeMotOuConsonne) {
                    if (rmsVoix < ambientRms) {
                        ambientRms = 0.90 * ambientRms + 0.10 * rmsVoix;
                    } else if (rmsVoix < threshold) {
                        ambientRms = Math.min(threshold * 1.5, 0.98 * ambientRms + 0.02 * rmsVoix);
                    }
                }
            }
        }

        lastSignalState = nouvelEtat;
        confirmationPercent = Math.min(100, (scoreCourant * 100) / SCORE_REQUIS);
        return nouvelEtat;
    }

    /**
     * Mesure la régularité périodique du signal vocal par autocorrélation normalisée (entre 0.0 et 1.0)
     * sur les périodes fondamentales de la voix humaine (80 Hz à 450 Hz).
     *  - Voix parlée / récitée (vibration des cordes vocales) : >= 0.45 (souvent 0.65 à 0.95)
     *  - Chuchotement ou souffle d'air (turbulence aléatoire) : < 0.35
     */
    private double calculerPeriodiciteCordesVocales(double[] signal, int n, float sampleRate) {
        int lagMin = Math.max(2, (int) (sampleRate / 450.0)); // période min (~2,2 ms)
        int lagMax = Math.min(n / 2, (int) (sampleRate / 80.0)); // période max (~12,5 ms)
        if (lagMax <= lagMin) {
            return 0.0;
        }

        // Fenêtre d'analyse de 50 ms prise au cœur de la tranche de 100 ms
        int debut = n / 5;
        int longueurFenetre = Math.min((int) (sampleRate * 0.05), n - debut - lagMax);
        if (longueurFenetre < 32) {
            debut = 0;
            longueurFenetre = n - lagMax;
        }
        if (longueurFenetre <= 16) {
            return 0.0;
        }

        int pas = (sampleRate > 24000f) ? 2 : 1;

        double energieOrigine = 0.0;
        for (int i = 0; i < longueurFenetre; i += pas) {
            double s = signal[debut + i];
            energieOrigine += s * s;
        }
        if (energieOrigine <= 1.0) {
            return 0.0;
        }

        double maxCorrelation = 0.0;
        for (int lag = lagMin; lag <= lagMax; lag += pas) {
            double produitCroise = 0.0;
            double energieDecalee = 0.0;
            for (int i = 0; i < longueurFenetre; i += pas) {
                double s1 = signal[debut + i];
                double s2 = signal[debut + i + lag];
                produitCroise += s1 * s2;
                energieDecalee += s2 * s2;
            }
            if (energieDecalee > 1.0) {
                double correlation = produitCroise / Math.sqrt(energieOrigine * energieDecalee);
                if (correlation > maxCorrelation) {
                    maxCorrelation = correlation;
                }
            }
        }
        return maxCorrelation;
    }
}
