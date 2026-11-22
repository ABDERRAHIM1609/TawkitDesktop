package com.tawkit.controller;

import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import javax.swing.SwingUtilities;

/**
 * Détection de la voix de l'Iqama via écoute microphone en arrière-plan et calcul RMS.
 * Géré par le Membre 3.
 */
public class IqamaVoiceDetector {

    public interface AudioLevelListener {
        void onAudioLevel(int rmsLevel, boolean thresholdExceeded);
    }

    private final AtomicBoolean isListening = new AtomicBoolean(false);
    private Thread captureThread;
    private TargetDataLine line;

    private int threshold = 2500;
    private Runnable onIqamaDetectedCallback;
    private AudioLevelListener levelListener;

    // Durée requise de dépassement continu pour confirmer l'Iqama (~2.5 secondes)
    private static final long SUSTAINED_DURATION_MS = 2500;

    public IqamaVoiceDetector() {
    }

    public void setThreshold(int threshold) {
        this.threshold = threshold;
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
        // Format requis : 16 kHz, 16 bits, Mono, Signed, Little-Endian
        AudioFormat format = new AudioFormat(16000.0f, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

        if (!AudioSystem.isLineSupported(info)) {
            System.err.println("[IqamaVoiceDetector] Entrée microphone 16kHz 16-bit non supportée sur ce système.");
            isListening.set(false);
            return;
        }

        try {
            line = (TargetDataLine) AudioSystem.getLine(info);
            // Tampon de 1/10 de seconde (1600 échantillons * 2 octets = 3200 octets)
            int bufferSize = 3200;
            line.open(format, bufferSize * 2);
            line.start();

            byte[] buffer = new byte[bufferSize];
            long consecutiveExceededStart = -1;

            while (isListening.get()) {
                int bytesRead = line.read(buffer, 0, buffer.length);
                if (bytesRead <= 0) {
                    continue;
                }

                // Conversion des octets en échantillons 16 bits (Little Endian)
                int numSamples = bytesRead / 2;
                long sumOfSquares = 0;

                for (int i = 0; i < numSamples; i++) {
                    int low = buffer[2 * i] & 0xFF;
                    int high = buffer[2 * i + 1];
                    short sample = (short) ((high << 8) | low);
                    sumOfSquares += (long) sample * sample;
                }

                // Calcul RMS selon la formule mathématique : RMS = sqrt( (1 / N) * sum(x_i^2) )
                int rms = (int) Math.sqrt((double) sumOfSquares / numSamples);
                boolean exceeded = (rms >= threshold);

                // Notification pour la barre de calibration de l'AdminDialog
                AudioLevelListener l = this.levelListener;
                if (l != null) {
                    SwingUtilities.invokeLater(() -> l.onAudioLevel(rms, exceeded));
                }

                // Détection continue pendant ~2.5s
                long now = System.currentTimeMillis();
                if (exceeded) {
                    if (consecutiveExceededStart == -1) {
                        consecutiveExceededStart = now;
                    } else if (now - consecutiveExceededStart >= SUSTAINED_DURATION_MS) {
                        System.out.println("[IqamaVoiceDetector] *** IQAMA DÉTECTÉE AU MICROPHONE ! (RMS=" + rms + " pendant " + (now - consecutiveExceededStart) + "ms) ***");
                        isListening.set(false);

                        Runnable cb = onIqamaDetectedCallback;
                        if (cb != null) {
                            SwingUtilities.invokeLater(cb);
                        }
                        break;
                    }
                } else {
                    // Tolérance aux micro-silences entre les phrases (200 ms)
                    if (consecutiveExceededStart != -1 && (now - consecutiveExceededStart > 300)) {
                        consecutiveExceededStart = -1;
                    }
                }
            }

        } catch (LineUnavailableException e) {
            System.err.println("[IqamaVoiceDetector] Microphone inaccessible : " + e.getMessage());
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
