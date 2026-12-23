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
 *       +---------(voix confirmée après délai de garde, minuteur, ou bouton)-----+
 *
 * Toutes les méthodes sont appelées par le thread de l'écran (Swing) : pas de synchronisation nécessaire.
 */
public class PrayerStateController {

    public enum AppState {
        DASHBOARD,       // l'écran principal avec les horaires
        ADHAN_PLAYING,   // l'Adhan est en cours de lecture
        BLACK_SCREEN     // écran sombre : délai de garde puis écoute de l'Iqama
    }

    private AppState currentState = AppState.DASHBOARD;

    private final MainFrame mainFrame;
    private final ConfigManager configManager;
    private final AdhanAudioPlayer audioPlayer;
    private final IqamaVoiceDetector voiceDetector;

    private Timer iqamaCountdownTimer;      // le minuteur qui compte chaque seconde
    private Timer voiceFeedbackTimer;       // rafraîchit la jauge vocale toutes les 100 ms sur l'écran noir
    private int remainingSeconds = 0;       // secondes restantes avant la fin de l'attente
    private int guardRemainingSeconds = 0;  // secondes restantes du délai de garde post-Adhan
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

        // 1. Lire la durée d'attente d'Iqama et le délai de garde après l'Adhan
        remainingSeconds = configManager.getIqamaMinutes(currentPrayerName) * 60;
        boolean micEnabled = configManager.isVoiceEnabled();
        guardRemainingSeconds = micEnabled ? configManager.getVoiceGuardSeconds() : 0;

        System.out.println("[PrayerStateController] BLACK_SCREEN (attente=" + remainingSeconds
                + "s, délai de garde micro=" + guardRemainingSeconds + "s)");

        // 2. Préparer et afficher l'écran noir
        BlackScreenPanel ecranNoir = mainFrame.getBlackScreenPanel();
        ecranNoir.setPrayerName(currentPrayerName);
        ecranNoir.setTotalIqamaSeconds(remainingSeconds);
        ecranNoir.updateCountdown(remainingSeconds, micEnabled);
        mainFrame.showBlackScreen();
        ecranNoir.updateVoiceFeedback(guardRemainingSeconds, 0, BlackScreenPanel.VOICE_STATE_SILENCE);

        // 3. Si le délai de garde vaut 0 s, on active le microphone immédiatement ;
        //    sinon, il s'activera automatiquement à la fin du délai de garde.
        if (micEnabled && guardRemainingSeconds <= 0) {
            activerEcouteMicrophone();
        }

        // 4. Lancer le minuteur principal (1 fois par seconde)
        iqamaCountdownTimer = new Timer(1000, e -> onCountdownTick());
        iqamaCountdownTimer.start();

        // 5. Lancer le rafraîchissement visuel de l'analyse vocale (toutes les 100 ms)
        if (micEnabled) {
            voiceFeedbackTimer = new Timer(100, e -> mettreAJourRetourVocal());
            voiceFeedbackTimer.start();
        }
    }

    /**
     * Configure et démarre le détecteur vocal intelligent.
     */
    private void activerEcouteMicrophone() {
        voiceDetector.setThreshold(configManager.getVoiceThreshold());
        voiceDetector.setPauseHoldMillis(configManager.getVoicePauseMs());
        voiceDetector.setPreferredMixerName(configManager.getVoiceDevice());
        voiceDetector.startListening(() -> finishIqamaWaiting());
    }

    /**
     * Transmet à l'écran noir l'état en direct du filtre vocal et le % de confirmation.
     */
    private void mettreAJourRetourVocal() {
        if (currentState != AppState.BLACK_SCREEN) {
            return;
        }
        BlackScreenPanel ecranNoir = mainFrame.getBlackScreenPanel();
        if (guardRemainingSeconds > 0) {
            ecranNoir.updateVoiceFeedback(guardRemainingSeconds, 0, BlackScreenPanel.VOICE_STATE_SILENCE);
            return;
        }

        int codeEtat = BlackScreenPanel.VOICE_STATE_SILENCE;
        IqamaVoiceDetector.SignalState etatSignal = voiceDetector.getDisplaySignalState();
        if (etatSignal == IqamaVoiceDetector.SignalState.VOICE_DETECTED) {
            codeEtat = BlackScreenPanel.VOICE_STATE_DETECTED;
        } else if (etatSignal == IqamaVoiceDetector.SignalState.NOISE_IGNORED) {
            codeEtat = BlackScreenPanel.VOICE_STATE_NOISE_IGNORED;
        }
        ecranNoir.updateVoiceFeedback(0, voiceDetector.getConfirmationPercent(), codeEtat);
    }

    /**
     * Appelée chaque seconde pendant l'attente.
     */
    private void onCountdownTick() {
        remainingSeconds--;

        boolean micEnabled = configManager.isVoiceEnabled();
        if (micEnabled && guardRemainingSeconds > 0) {
            guardRemainingSeconds--;
            if (guardRemainingSeconds == 0) {
                System.out.println("[PrayerStateController] Fin du délai de garde : activation du microphone.");
                activerEcouteMicrophone();
            }
        }

        boolean micActifOuEnGarde = micEnabled && (guardRemainingSeconds > 0 || voiceDetector.isListening());
        mainFrame.getBlackScreenPanel().updateCountdown(remainingSeconds, micActifOuEnGarde);

        if (remainingSeconds <= 0) {
            finishIqamaWaiting(); // le temps est écoulé sans avoir entendu l'Iqama
        }
    }

    /**
     * RETOUR AU TABLEAU DE BORD.
     * Appelée dans 3 cas : voix confirmée au micro, minuteur à 00:00, ou clic sur le bouton / touche Espace.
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
        if (voiceFeedbackTimer != null) {
            voiceFeedbackTimer.stop();
            voiceFeedbackTimer = null;
        }
        voiceDetector.stopListening();
        audioPlayer.stop();

        currentState = AppState.DASHBOARD;
        mainFrame.showDashboard();
    }
}
