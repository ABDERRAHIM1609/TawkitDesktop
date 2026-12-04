package com.tawkit.controller;

import com.tawkit.model.ConfigManager;
import com.tawkit.view.BlackScreenPanel;
import com.tawkit.view.MainFrame;

import javax.swing.Timer;

/**
 * Le "chef d'orchestre" de l'application : il gère les 3 états (la machine à états).
 *
 *   DASHBOARD  --(heure de prière)-->  ADHAN_PLAYING  --(fin de l'Adhan)-->  BLACK_SCREEN
 *       ^                                                                        |
 *       +------------(voix détectée au micro, fin du minuteur, ou bouton)--------+
 *
 * Toutes les méthodes sont appelées par le thread de l'écran (Swing) : pas de synchronisation nécessaire.
 */
public class PrayerStateController {

    public enum AppState {
        DASHBOARD,       // l'écran principal avec les horaires
        ADHAN_PLAYING,   // l'Adhan est en cours de lecture
        BLACK_SCREEN     // écran sombre : on attend l'Iqama
    }

    private AppState currentState = AppState.DASHBOARD;

    private final MainFrame mainFrame;
    private final ConfigManager configManager;
    private final AdhanAudioPlayer audioPlayer;
    private final IqamaVoiceDetector voiceDetector;

    private Timer iqamaCountdownTimer;      // le minuteur qui compte chaque seconde
    private int remainingSeconds = 0;       // secondes restantes avant la fin de l'attente
    private String currentPrayerName = "Dohr";

    public PrayerStateController(MainFrame mainFrame, ConfigManager configManager,
                                 AdhanAudioPlayer audioPlayer, IqamaVoiceDetector voiceDetector) {
        this.mainFrame = mainFrame;
        this.configManager = configManager;
        this.audioPlayer = audioPlayer;
        this.voiceDetector = voiceDetector;
    }

    public AppState getCurrentState() {
        return currentState;
    }

    /**
     * ÉTAT 2 : lance l'Adhan.
     * Appelée par TimeCheckService quand l'horloge atteint l'heure d'une prière.
     */
    public void startAdhanSequence(String prayerName) {
        if (currentState != AppState.DASHBOARD) {
            return; // une séquence est déjà en cours
        }

        currentPrayerName = (prayerName != null) ? prayerName : "Dohr";
        currentState = AppState.ADHAN_PLAYING;
        System.out.println("[PrayerStateController] ADHAN_PLAYING pour " + currentPrayerName);

        // Quand l'Adhan sera fini, on passera à l'écran noir
        audioPlayer.playAdhan(() -> transitionToBlackScreen());
    }

    /**
     * ÉTAT 3 : écran noir pendant l'attente de l'Iqama.
     */
    private void transitionToBlackScreen() {
        if (currentState != AppState.ADHAN_PLAYING) {
            return;
        }
        currentState = AppState.BLACK_SCREEN;
        System.out.println("[PrayerStateController] BLACK_SCREEN (attente de l'Iqama)");

        // 1. Préparer et afficher l'écran noir
        remainingSeconds = configManager.getIqamaMinutes(currentPrayerName) * 60;
        boolean micEnabled = configManager.isVoiceEnabled();

        BlackScreenPanel ecranNoir = mainFrame.getBlackScreenPanel();
        ecranNoir.setPrayerName(currentPrayerName);
        ecranNoir.setTotalIqamaSeconds(remainingSeconds);
        ecranNoir.updateCountdown(remainingSeconds, micEnabled);
        mainFrame.showBlackScreen();

        // 2. Lancer le minuteur : une fois par seconde, on diminue le temps restant
        iqamaCountdownTimer = new Timer(1000, e -> onCountdownTick());
        iqamaCountdownTimer.start();

        // 3. Écouter le microphone ; si on entend l'Iqama, on retourne au tableau de bord
        if (micEnabled) {
            voiceDetector.setThreshold(configManager.getVoiceThreshold());
            voiceDetector.startListening(() -> finishIqamaWaiting());
        }
    }

    /**
     * Appelée chaque seconde pendant l'attente.
     */
    private void onCountdownTick() {
        remainingSeconds--;
        boolean micActive = configManager.isVoiceEnabled() && voiceDetector.isListening();
        mainFrame.getBlackScreenPanel().updateCountdown(remainingSeconds, micActive);

        if (remainingSeconds <= 0) {
            finishIqamaWaiting(); // le temps est écoulé sans avoir entendu l'Iqama
        }
    }

    /**
     * RETOUR AU TABLEAU DE BORD.
     * Appelée dans 3 cas : voix détectée au micro, minuteur à 00:00, ou clic sur le bouton / touche Espace.
     */
    public void finishIqamaWaiting() {
        if (currentState != AppState.BLACK_SCREEN) {
            return;
        }
        System.out.println("[PrayerStateController] Retour au DASHBOARD");

        if (iqamaCountdownTimer != null) {
            iqamaCountdownTimer.stop();
            iqamaCountdownTimer = null;
        }
        voiceDetector.stopListening();
        audioPlayer.stop();

        currentState = AppState.DASHBOARD;
        mainFrame.showDashboard();
    }
}
