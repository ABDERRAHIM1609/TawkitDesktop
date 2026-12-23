package com.tawkit.controller;

import java.io.File;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.swing.SwingUtilities;

/**
 * Joue le fichier audio de l'Adhan (adhan.wav).
 * Quand la lecture se termine, elle exécute le code qu'on lui a donné ("callback").
 */
public class AdhanAudioPlayer {

    private final File audioFile;
    private Clip clip;            // le lecteur audio de Java (null si rien ne joue)
    private Runnable onFinished;  // le code à exécuter quand l'Adhan se termine

    public AdhanAudioPlayer() {  // Constructeur par défaut (sans paramètre)
        this.audioFile = new File("resources/audio/adhan.wav");
    }

    public AdhanAudioPlayer(File audioFile) {  // Constructeur si on a choisi file 
        this.audioFile = audioFile;
        this.clip = null;  // you dont need to do it
        this.onFinished = null; //  par defaut
    }



    /**
     * Lance la lecture de l'Adhan.
     * @param onFinished code exécuté quand l'Adhan se termine tout seul (pas si on appelle stop())  // commentaire Javadoc
     */
    public void playAdhan(Runnable onFinished) {  
        stop();
        this.onFinished = onFinished;

        if (!audioFile.exists()) {
            System.err.println("[AdhanAudioPlayer] Fichier audio introuvable : "   );
            terminer(); // pas de son : on passe directement à la suite pour ne pas bloquer le cycle
            return;
        }

        try {
            AudioInputStream flux = AudioSystem.getAudioInputStream(audioFile);
            Clip lecteur = AudioSystem.getClip();   
            lecteur.open(flux);                     
            clip = lecteur;                          

            
            // Java nous prévient avec un événement STOP quand la piste est terminée.
            // On vérifie "lecteur == clip" pour ignorer le STOP d'un ancien lecteur déjà remplacé.
            lecteur.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP && lecteur == clip) {
                    terminer();
                }
            });

            lecteur.start();
        } catch (Exception e) {
            System.err.println("[AdhanAudioPlayer] Erreur lors de la lecture audio : " + e.getMessage());
            terminer();
        }
    }

    /**
     * Arrête le son immédiatement. Dans ce cas, le code "onFinished" n'est PAS exécuté.
     */
    public void stop() {
        onFinished = null;
        fermerClip();
    }

    /**
     * Appelée quand l'Adhan est fini : on ferme le lecteur et on exécute le code "onFinished".
     */
    private void terminer() {
        fermerClip();
        Runnable suite = onFinished;
        onFinished = null;
        if (suite != null) {
            // Le son se termine dans un autre "thread" ; on revient sur le thread de l'écran
            // (le thread Swing) avant d'exécuter la suite.
            SwingUtilities.invokeLater(suite);
        }
    }

    private void fermerClip() {
        Clip ancien = clip;
        clip = null;
        if (ancien != null) {
            ancien.close(); // close() arrête aussi la lecture si elle est en cours
        }
    }

    public boolean isPlaying() {
        return clip != null && clip.isRunning();
    }

    // Position et durée en microsecondes (utilisées par la barre de progression de l'administration)
    public long getMicrosecondPosition() {
        return (clip != null) ? clip.getMicrosecondPosition() : 0;
    }

    public long getMicrosecondLength() {
        return (clip != null) ? clip.getMicrosecondLength() : 0;
    }
}

