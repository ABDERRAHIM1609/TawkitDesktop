package com.tawkit.controller;

import java.io.File;
import java.io.IOException;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * Lecteur audio de l'Adhan avec détection de fin de lecture.
 * Géré par le Membre 3.
 */
public class AdhanAudioPlayer {

    private static final String DEFAULT_AUDIO_PATH = "resources/audio/adhan.wav";
    private final File audioFile;
    private Clip currentClip;
    private boolean isPlaying = false;

    public AdhanAudioPlayer() {
        this(new File(DEFAULT_AUDIO_PATH));
    }

    public AdhanAudioPlayer(File audioFile) {
        this.audioFile = audioFile;
    }

    /**
     * Lance la lecture de l'Adhan et exécute onFinished dès la fin de piste.
     */
    public synchronized void playAdhan(Runnable onFinished) {
        stop();

        if (!audioFile.exists()) {
            System.err.println("[AdhanAudioPlayer] Fichier audio introuvable : " + audioFile.getAbsolutePath());
            if (onFinished != null) {
                // Si l'audio n'est pas trouvé, basculer tout de suite vers l'écran noir pour ne pas bloquer le cycle
                onFinished.run();
            }
            return;
        }

        try {
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(audioFile);
            currentClip = AudioSystem.getClip();
            currentClip.open(audioStream);

            isPlaying = true;
            System.out.println("[AdhanAudioPlayer] Lecture de l'Adhan démarrée (" + audioFile.getName() + ")...");

            // LineListener qui détecte l'événement LineEvent.Type.STOP
            currentClip.addLineListener(new LineListener() {
                private boolean handled = false;

                @Override
                public void update(LineEvent event) {
                    if (event.getType() == LineEvent.Type.STOP) {
                        synchronized (AdhanAudioPlayer.this) {
                            if (handled) return;
                            handled = true;
                            isPlaying = false;
                            System.out.println("[AdhanAudioPlayer] Fin de l'Adhan détectée (LineEvent.Type.STOP).");
                            cleanupClip();
                        }
                        if (onFinished != null) {
                            onFinished.run();
                        }
                    }
                }
            });

            currentClip.start();

        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            System.err.println("[AdhanAudioPlayer] Erreur lors de la lecture audio : " + e.getMessage());
            isPlaying = false;
            cleanupClip();
            if (onFinished != null) {
                onFinished.run();
            }
        }
    }

    public synchronized void stop() {
        isPlaying = false;
        cleanupClip();
    }

    private synchronized void cleanupClip() {
        if (currentClip != null) {
            try {
                if (currentClip.isRunning()) {
                    currentClip.stop();
                }
                currentClip.close();
            } catch (Exception ignored) {
            }
            currentClip = null;
        }
    }

    public synchronized boolean isPlaying() {
        return isPlaying && currentClip != null && currentClip.isRunning();
    }

    public synchronized long getMicrosecondPosition() {
        return (currentClip != null) ? currentClip.getMicrosecondPosition() : 0;
    }

    public synchronized long getMicrosecondLength() {
        return (currentClip != null) ? currentClip.getMicrosecondLength() : 0;
    }
}
