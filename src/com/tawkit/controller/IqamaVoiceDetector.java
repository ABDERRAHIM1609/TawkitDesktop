package com.tawkit.controller;

import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import javax.swing.SwingUtilities;

/**
 * Détection intelligente et robuste de la voix de l'Iqama via microphone.
 * Utilise une fenêtre d'activité vocale et calcul d'énergie RMS avec repli multi-fréquences.
 * Géré par le Membre 3.
 */
public class IqamaVoiceDetector {

    public interface AudioLevelListener {
        void onAudioLevel(int rmsLevel, boolean thresholdExceeded);
    }

    private final AtomicBoolean isListening = new AtomicBoolean(false);
    private Thread captureThread;
    private TargetDataLine line;

    // Seuil de détection par défaut (calibré pour une voix normale à 1-2 mètres du micro)
    private int threshold = 1200;
    private Runnable onIqamaDetectedCallback;
    private AudioLevelListener levelListener;

    // Score d'activité vocale requis pour confirmer l'Iqama (~1,2s de voix cumulée)
    private static final int REQUIRED_VOICE_SCORE = 1200;

    public IqamaVoiceDetector() {
    }

    public void setThreshold(int threshold) {
        this.threshold = Math.max(200, threshold);
    }

    public int getThreshold() {
        return threshold;
    }

    public void setAudioLevelListener(AudioLevelListener listener) {
        this.levelListener = listener;
    }

    /**
     * Démarre l'écoute microphone en arrière-plan.
     * @param onIqamaDetected callback exécuté lors de la détection confirmée de l'Iqama
     */
    public synchronized void startListening(Runnable onIqamaDetected) {
        if (isListening.get()) {
            return;
        }

        this.onIqamaDetectedCallback = onIqamaDetected;
        isListening.set(true);

        captureThread = new Thread(this::captureLoop, "Tawkit-IqamaVoiceDetector");
        captureThread.setDaemon(true);
        captureThread.start();
        System.out.println("[IqamaVoiceDetector] Écoute micro démarrée (Seuil RMS = " + threshold + ").");
    }

    /**
     * Arrête l'écoute du microphone et libère les ressources audio.
     */
    public synchronized void stopListening() {
        if (!isListening.get()) {
            return;
        }

        isListening.set(false);

        if (line != null) {
            try {
                line.stop();
                line.close();
            } catch (Exception ignored) {
            }
            line = null;
        }

        if (captureThread != null) {
            captureThread.interrupt();
            captureThread = null;
        }
        System.out.println("[IqamaVoiceDetector] Écoute micro arrêtée.");
    }

    public boolean isListening() {
        return isListening.get();
    }

    private void captureLoop() {
        // Recherche de la meilleure fréquence supportée (16kHz, 44.1kHz, 48kHz, 8kHz)
        float[] sampleRates = { 16000.0f, 44100.0f, 48000.0f, 8000.0f };
        AudioFormat selectedFormat = null;
        DataLine.Info selectedInfo = null;

        for (float rate : sampleRates) {
            AudioFormat format = new AudioFormat(rate, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
            if (AudioSystem.isLineSupported(info)) {
                selectedFormat = format;
                selectedInfo = info;
                break;
            }
        }

        if (selectedFormat == null || selectedInfo == null) {
            System.err.println("[IqamaVoiceDetector] Aucun microphone 16-bit mono disponible sur ce système.");
            isListening.set(false);
            return;
        }

        try {
            line = (TargetDataLine) AudioSystem.getLine(selectedInfo);
            int sampleRate = (int) selectedFormat.getSampleRate();
            // Tampon de ~100 ms (sampleRate / 10 échantillons * 2 octets)
            int samplesPerBuffer = sampleRate / 10;
            int bufferSize = samplesPerBuffer * 2;

            line.open(selectedFormat, bufferSize * 4);
            line.start();
            System.out.println("[IqamaVoiceDetector] Ligne microphone ouverte à " + sampleRate + " Hz.");

            byte[] buffer = new byte[bufferSize];
            int voiceScore = 0;
            long lastLogTime = 0;

            while (isListening.get()) {
                int bytesRead = line.read(buffer, 0, buffer.length);
                if (bytesRead <= 0) {
                    continue;
                }

                // Conversion en échantillons 16 bits signés (Little-Endian)
                int numSamples = bytesRead / 2;
                long sumOfSquares = 0;

                for (int i = 0; i < numSamples; i++) {
                    int low = buffer[2 * i] & 0xFF;
                    int high = buffer[2 * i + 1];
                    short sample = (short) ((high << 8) | low);
                    sumOfSquares += (long) sample * sample;
                }

                // Calcul mathématique du RMS : sqrt( (1 / N) * sum(x_i^2) )
                int rms = (int) Math.sqrt((double) sumOfSquares / numSamples);
                boolean exceeded = (rms >= threshold);

                // Notification pour la barre de calibration de l'AdminDialog
                AudioLevelListener l = this.levelListener;
                if (l != null) {
                    SwingUtilities.invokeLater(() -> l.onAudioLevel(rms, exceeded));
                }

                // Algorithme à intégration d'activité vocale (Leaky Integrator)
                // Résistant aux micro-pauses naturelles entre les mots de l'Iqama
                if (exceeded) {
                    // Accumule du score d'activité vocale (+100 par tranche de 100ms)
                    voiceScore = Math.min(REQUIRED_VOICE_SCORE + 200, voiceScore + 100);
                } else {
                    // Décroissance douce pendant les respirations (-35 par tranche de 100ms)
                    voiceScore = Math.max(0, voiceScore - 35);
                }

                long now = System.currentTimeMillis();
                if (voiceScore > 200 && now - lastLogTime > 400) {
                    lastLogTime = now;
                    System.out.println("[IqamaVoiceDetector] Énergie vocale détectée : RMS=" + rms + " | Score=" + voiceScore + "/" + REQUIRED_VOICE_SCORE);
                }

                // Si le score atteint la cible (~1,2s de parole continue/rythmée)
                if (voiceScore >= REQUIRED_VOICE_SCORE) {
                    System.out.println("=================================================================");
                    System.out.println("[IqamaVoiceDetector] *** IQAMA DÉTECTÉE AVEC SUCCÈS ! (RMS=" + rms + ") ***");
                    System.out.println("=================================================================");

                    isListening.set(false);

                    Runnable cb = onIqamaDetectedCallback;
                    if (cb != null) {
                        SwingUtilities.invokeLater(cb);
                    }
                    break;
                }
            }

        } catch (LineUnavailableException e) {
            System.err.println("[IqamaVoiceDetector] Microphone inaccessible (peut-être utilisé par une autre app) : " + e.getMessage());
        } catch (Exception e) {
            if (isListening.get()) {
                System.err.println("[IqamaVoiceDetector] Exception boucle audio : " + e.getMessage());
            }
        } finally {
            if (line != null) {
                try {
                    line.stop();
                    line.close();
                } catch (Exception ignored) {
                }
                line = null;
            }
            isListening.set(false);
        }
    }
}
