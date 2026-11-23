package com.tawkit.controller;

import com.tawkit.model.ConfigManager;
import com.tawkit.view.BlackScreenPanel;
import com.tawkit.view.MainFrame;

import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Chef d'orchestre de la machine à états de l'application Tawkit :
 * DASHBOARD -> ADHAN_PLAYING -> BLACK_SCREEN (Attente Iqama) -> DASHBOARD.
 * Géré par le Membre 3.
 */
public class PrayerStateController {

    public enum AppState {
        DASHBOARD,
        ADHAN_PLAYING,
        BLACK_SCREEN
    }

    private AppState currentState = AppState.DASHBOARD;

    private final MainFrame mainFrame;
    private final ConfigManager configManager;
    private final AdhanAudioPlayer audioPlayer;
    private final IqamaVoiceDetector voiceDetector;

    private Timer iqamaCountdownTimer;
    private final AtomicInteger remainingSeconds = new AtomicInteger(0);
    private String currentPrayerName = "Dohr";

    public PrayerStateController(MainFrame mainFrame, ConfigManager configManager,
                                 AdhanAudioPlayer audioPlayer, IqamaVoiceDetector voiceDetector) {
        this.mainFrame = mainFrame;
        this.configManager = configManager;
        this.audioPlayer = audioPlayer;
        this.voiceDetector = voiceDetector;

        // Branchement du déclenchement manuel sur l'écran d'attente (Bouton / Touche Espace)
        this.mainFrame.getBlackScreenPanel().setOnManualIqamaTrigger(this::triggerIqamaDetected);
    }

    public synchronized AppState getCurrentState() {
        return currentState;
    }

    /**
     * DÉCLENCHEMENT DE L'ÉTAT ADHAN (ADHAN_PLAYING).
     * Appelé par Membre 1 (TimeCheckService) dès que l'horloge atteint l'heure exacte d'une prière.
     */
    public synchronized void startAdhanSequence(String prayerName) {
        if (currentState != AppState.DASHBOARD) {
            System.out.println("[PrayerStateController] Séquence ignorée : état actuel = " + currentState);
            return;
        }

        this.currentPrayerName = (prayerName != null) ? prayerName : "Dohr";
        this.currentState = AppState.ADHAN_PLAYING;
        System.out.println("[PrayerStateController] >>> ÉTAT 2 : ADHAN_PLAYING pour " + currentPrayerName);

        // Lance la lecture audio de l'Adhan
        audioPlayer.playAdhan(() -> {
            // Callback exécuté dès que l'audio de l'Adhan se termine
            SwingUtilities.invokeLater(this::transitionToBlackScreen);
        });
    }

    /**
     * DÉCLENCHEMENT DE L'ÉTAT ATTENTE IQAMA (BLACK_SCREEN).
     * Dès que le son de l'Adhan se termine.
     */
    private synchronized void transitionToBlackScreen() {
        if (currentState != AppState.ADHAN_PLAYING) {
            return;
        }

        currentState = AppState.BLACK_SCREEN;
        System.out.println("[PrayerStateController] >>> ÉTAT 3 : BLACK_SCREEN (Attente Iqama)");

        // 1. Configure et bascule sur l'écran d'attente (Appel Membre 3 -> Membre 2)
        int minutes = configManager.getIqamaMinutes(currentPrayerName);
        int totalSecs = minutes * 60;
        remainingSeconds.set(totalSecs);

        boolean micEnabled = configManager.isVoiceEnabled();

        mainFrame.getBlackScreenPanel().setPrayerName(currentPrayerName);
        mainFrame.getBlackScreenPanel().setTotalIqamaSeconds(totalSecs);
        mainFrame.getBlackScreenPanel().updateCountdown(totalSecs, micEnabled);
        mainFrame.showBlackScreen();

        // 2. Démarre le minuteur de compte à rebours
        if (iqamaCountdownTimer != null && iqamaCountdownTimer.isRunning()) {
            iqamaCountdownTimer.stop();
        }

        iqamaCountdownTimer = new Timer(1000, e -> onCountdownTick());
        iqamaCountdownTimer.start();

        // 3. Activation du microphone en arrière-plan
        if (micEnabled) {
            voiceDetector.setThreshold(configManager.getVoiceThreshold());
            voiceDetector.startListening(() -> {
                System.out.println("[PrayerStateController] Condition A (Prioritaire) : Iqama confirmée au microphone !");
                finishIqamaWaiting("Détection vocale Microphone");
            });
        }
    }

    private void onCountdownTick() {
        int secondsLeft = remainingSeconds.decrementAndGet();
        boolean micEnabled = configManager.isVoiceEnabled() && voiceDetector.isListening();

        mainFrame.getBlackScreenPanel().updateCountdown(secondsLeft, micEnabled);

        if (secondsLeft <= 0) {
            System.out.println("[PrayerStateController] Condition B (Secours) : Minuteur Iqama écoulé (00:00).");
            finishIqamaWaiting("Fin Minuteur (00:00)");
        }
    }

    /**
     * Déclenchement manuel ou test immédiat de l'Iqama (Touche Espace ou bouton).
     */
    public synchronized void triggerIqamaDetected() {
        finishIqamaWaiting("Déclenchement manuel (Espace / Bouton Iqama)");
    }

    /**
     * RETOUR À L'ÉTAT INITIAL (DASHBOARD).
     * Déclenché soit par détection micro (Condition A), soit par fin du minuteur (Condition B),
     * soit par déclenchement manuel.
     */
    public synchronized void finishIqamaWaiting(String reason) {
        if (currentState != AppState.BLACK_SCREEN) {
            return;
        }

        System.out.println("[PrayerStateController] >>> RETOUR ÉTAT INITIAL (DASHBOARD) - Raison : " + reason);

        // Arrêt immédiat du minuteur
        if (iqamaCountdownTimer != null) {
            iqamaCountdownTimer.stop();
            iqamaCountdownTimer = null;
        }

        // Coupure du micro
        voiceDetector.stopListening();

        // Arrêt de toute lecture sonore
        audioPlayer.stop();

        // Retour instantané au DASHBOARD (Appel Membre 3 -> Membre 2)
        currentState = AppState.DASHBOARD;
        mainFrame.showDashboard();
    }

    /**
     * Annule manuellement toute séquence en cours et retourne au tableau de bord.
     */
    public synchronized void cancelSequence() {
        if (currentState == AppState.DASHBOARD) return;

        System.out.println("[PrayerStateController] Annulation manuelle de la séquence en cours.");
        if (iqamaCountdownTimer != null) {
            iqamaCountdownTimer.stop();
            iqamaCountdownTimer = null;
        }
        audioPlayer.stop();
        voiceDetector.stopListening();

        currentState = AppState.DASHBOARD;
        mainFrame.showDashboard();
    }
}
