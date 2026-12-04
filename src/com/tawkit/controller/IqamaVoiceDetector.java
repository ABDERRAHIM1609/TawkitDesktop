package com.tawkit.controller;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.TargetDataLine;
import javax.swing.SwingUtilities;

/**
 * Écoute le microphone et détecte quand quelqu'un parle (l'Iqama).
 *
 * Principe :
 *  1. On lit le son par petits morceaux de 100 ms.
 *  2. Pour chaque morceau on calcule le "niveau sonore" (RMS).
 *  3. Si le niveau dépasse le seuil, on augmente un score ; sinon le score diminue doucement.
 *  4. Quand le score est assez haut (environ 1,2 s de voix), l'Iqama est détectée.
 *
 * L'écoute tourne dans un "thread" séparé pour ne pas bloquer l'écran.
 */
public class IqamaVoiceDetector {

    // Score à atteindre pour confirmer l'Iqama (le score monte de 100 par morceau bruyant)
    private static final int SCORE_REQUIS = 1200;

    // "volatile" : ces variables sont lues et modifiées par deux threads (l'écran et l'écoute)
    private volatile boolean listening = false;
    private volatile int lastRms = 0;
    private volatile TargetDataLine line;

    private int threshold = 1200;   // niveau sonore à dépasser pour compter comme "voix"
    private Runnable onIqamaDetected;

    public void setThreshold(int threshold) {
        this.threshold = Math.max(200, threshold);
    }

    public int getThreshold() {
        return threshold;
    }

    /**
     * Le dernier niveau sonore mesuré (sert au vumètre de l'administration).
     */
    public int getLastRms() {
        return lastRms;
    }

    public boolean isListening() {
        return listening;
    }

    /**
     * Démarre l'écoute du microphone.
     * @param onIqamaDetected code exécuté quand l'Iqama est détectée (peut être null pour un simple test)
     */
    public void startListening(Runnable onIqamaDetected) {
        if (listening) {
            return;
        }
        this.onIqamaDetected = onIqamaDetected;
        listening = true;

        Thread thread = new Thread(() -> captureLoop(), "Tawkit-IqamaVoiceDetector");
        thread.setDaemon(true); // ce thread ne bloque pas la fermeture du programme
        thread.start();
    }

    /**
     * Arrête l'écoute et libère le microphone.
     */
    public void stopListening() {
        listening = false;
        fermerLigne();
    }

    private void fermerLigne() {
        TargetDataLine ligne = line;
        line = null;
        if (ligne != null) {
            ligne.stop();
            ligne.close();
        }
    }

    /**
     * La boucle d'écoute (exécutée dans le thread séparé).
     */
    private void captureLoop() {
        // On cherche une fréquence d'échantillonnage acceptée par le microphone
        AudioFormat format = null;
        DataLine.Info info = null;
        for (float frequence : new float[] { 16000f, 44100f, 48000f, 8000f }) {
            AudioFormat essai = new AudioFormat(frequence, 16, 1, true, false); // 16 bits, mono
            DataLine.Info infoEssai = new DataLine.Info(TargetDataLine.class, essai);
            if (AudioSystem.isLineSupported(infoEssai)) {
                format = essai;
                info = infoEssai;
                break;
            }
        }

        if (format == null) {
            System.err.println("[IqamaVoiceDetector] Aucun microphone disponible sur ce système.");
            listening = false;
            return;
        }

        try {
            TargetDataLine ligne = (TargetDataLine) AudioSystem.getLine(info);
            int echantillonsParMorceau = (int) format.getSampleRate() / 10; // 100 ms de son
            byte[] morceau = new byte[echantillonsParMorceau * 2];          // 2 octets par échantillon

            ligne.open(format, morceau.length * 4);
            ligne.start();
            line = ligne;

            int score = 0;
            while (listening) {
                int octetsLus = ligne.read(morceau, 0, morceau.length);
                if (octetsLus <= 0) {
                    continue;
                }

                lastRms = calculerRms(morceau, octetsLus);

                if (lastRms >= threshold) {
                    score = Math.min(SCORE_REQUIS + 200, score + 100); // voix : le score monte
                } else {
                    score = Math.max(0, score - 35);                   // silence : il redescend doucement
                }

                if (score >= SCORE_REQUIS) {
                    System.out.println("[IqamaVoiceDetector] Iqama détectée (niveau " + lastRms + ")");
                    listening = false;
                    if (onIqamaDetected != null) {
                        // On revient sur le thread de l'écran avant d'exécuter la suite
                        SwingUtilities.invokeLater(onIqamaDetected);
                    }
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
     * Calcule le niveau sonore RMS d'un morceau de son :
     * racine carrée de la moyenne des carrés des échantillons.
     */
    private int calculerRms(byte[] octets, int nombreOctets) {
        int nombreEchantillons = nombreOctets / 2;
        long sommeDesCarres = 0;

        for (int i = 0; i < nombreEchantillons; i++) {
            // Chaque échantillon est sur 2 octets (petit-boutiste) : octet faible puis octet fort
            int faible = octets[2 * i] & 0xFF;
            int fort = octets[2 * i + 1];
            short echantillon = (short) ((fort << 8) | faible);
            sommeDesCarres += (long) echantillon * echantillon;
        }
        return (int) Math.sqrt((double) sommeDesCarres / nombreEchantillons);
    }
}
