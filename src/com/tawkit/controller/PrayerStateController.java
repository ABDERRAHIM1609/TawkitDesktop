package com.tawkit.controller;

import com.tawkit.model.ConfigManager;
import com.tawkit.view.BlackScreenPanel;
import com.tawkit.view.MainFrame;

import javax.swing.Timer;

/**
 * Le "chef d'orchestre" de l'application : il gère les 4 états du cycle de la prière (machine à états).
 *
 *   1. DASHBOARD  --(heure de prière)-->  2. ADHAN_PLAYING  --(fin de l'Adhan)-->  3. BLACK_SCREEN (Attente Iqama : 10 min)
 *        ^                                                                                      |
 *        |                                            (voix Iqama confirmée au micro, 00:00, ou touche Espace)
 *        |                                                                                      v
 *        +------------------(fin des 5 min de prière, ou touche Espace)----------  4. PRAYER_IN_PROGRESS (Écran 100 % Noir : 5 min)
 *
 * Toutes les méthodes sont appelées sur le thread graphique (Swing / EDT).
 */
public class PrayerStateController {

    public enum AppState {
        DASHBOARD,          // 1. L'écran principal avec les horaires
        ADHAN_PLAYING,      // 2. L'Adhan est en cours de lecture
        BLACK_SCREEN,       // 3. Attente de l'Iqama après l'Adhan (compteur 10 min + écoute micro)
        PRAYER_IN_PROGRESS  // 4. Prière en cours après l'Iqama (interface 100 % noire pendant 5 min)
    }

    private AppState currentState = AppState.DASHBOARD;

    private final MainFrame mainFrame;
    private final ConfigManager configManager;
    private final AdhanAudioPlayer audioPlayer;
    private final IqamaVoiceDetector voiceDetector;

    private Timer iqamaCountdownTimer;      // minuteur principal (1 tick par seconde : Iqama puis Prière)
    private Timer voiceFeedbackTimer;       // rafraîchit la jauge vocale toutes les 100 ms pendant l'attente d'Iqama
    private int remainingSeconds = 0;       // secondes restantes du compteur actif (10 min puis 5 min)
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
     * Appelée par TimeCheckService quand l'horloge atteint l'heure d'une prière (ou via "Simuler").
     */
    public void startAdhanSequence(String prayerName) {
        if (currentState != AppState.DASHBOARD) {
            return; // une séquence est déjà en cours
        }

        currentPrayerName = (prayerName != null) ? prayerName : "Dohr";
        currentState = AppState.ADHAN_PLAYING;
        System.out.println("[PrayerStateController] ADHAN_PLAYING pour " + currentPrayerName);

        // Quand l'Adhan sera fini, on passera au compteur d'attente de l'Iqama (10 min)
        audioPlayer.playAdhan(() -> transitionToBlackScreen());
    }

    /**
     * ÉTAT 3 : attente de l'Iqama après l'Adhan (compteur de 10 min par défaut + écoute micro).
     */
    private void transitionToBlackScreen() {
        if (currentState != AppState.ADHAN_PLAYING) {
            return;
        }
        currentState = AppState.BLACK_SCREEN;

        // 1. Lire la durée d'attente d'Iqama (ex: 10 min) et le délai de garde après l'Adhan (ex: 10 s)
        remainingSeconds = configManager.getIqamaMinutes(currentPrayerName) * 60;
        boolean micEnabled = configManager.isVoiceEnabled();
        guardRemainingSeconds = micEnabled ? configManager.getVoiceGuardSeconds() : 0;

        System.out.println("[PrayerStateController] BLACK_SCREEN - Attente Iqama (" + remainingSeconds
                + "s, délai de garde micro=" + guardRemainingSeconds + "s)");

        // 2. Préparer et afficher l'écran d'attente de l'Iqama
        BlackScreenPanel ecranNoir = mainFrame.getBlackScreenPanel();
        ecranNoir.setPrayerInProgressMode(false);
        ecranNoir.setPrayerName(currentPrayerName);
        ecranNoir.setTotalIqamaSeconds(remainingSeconds);
        ecranNoir.updateCountdown(remainingSeconds, micEnabled);
        mainFrame.showBlackScreen();
        ecranNoir.updateVoiceFeedback(guardRemainingSeconds, 0, BlackScreenPanel.VOICE_STATE_SILENCE);

        // 3. Activer le micro immédiatement si le délai de garde vaut 0 s
        if (micEnabled && guardRemainingSeconds <= 0) {
            activerEcouteMicrophone();
        }

        // 4. Lancer le minuteur d'attente de l'Iqama (1 fois par seconde)
        arreterMinuteurs();
        iqamaCountdownTimer = new Timer(1000, e -> onIqamaCountdownTick());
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
     * Appelée chaque seconde pendant l'attente de l'Iqama (compteur 1 : 10 minutes).
     */
    private void onIqamaCountdownTick() {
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
            finishIqamaWaiting(); // fin des 10 min sans détection vocale -> on passe à l'écran noir de la prière
        }
    }

    /**
     * FIN DE L'ATTENTE DE L'IQAMA -> PASSAGE À L'ÉTAT 4 (ÉCRAN 100 % NOIR PENDANT LA PRIÈRE, 5 MIN).
     * Appelée dès que : la voix de l'Iqama est confirmée au micro, le compteur de 10 min atteint 00:00,
     * ou l'utilisateur appuie sur Espace / le bouton.
     */
    public void finishIqamaWaiting() {
        if (currentState != AppState.BLACK_SCREEN) {
            return;
        }

        // On coupe immédiatement le microphone et les timers de l'Iqama
        arreterMinuteurs();
        voiceDetector.stopListening();
        audioPlayer.stop();

        // Passage à l'ÉTAT 4 : interface 100 % noire pendant la durée de la prière (5 min par défaut)
        currentState = AppState.PRAYER_IN_PROGRESS;
        remainingSeconds = configManager.getPrayerDurationMinutes() * 60;
        System.out.println("[PrayerStateController] PRAYER_IN_PROGRESS - Écran noir pendant la prière ("
                + remainingSeconds + "s)");

        BlackScreenPanel ecranNoir = mainFrame.getBlackScreenPanel();
        ecranNoir.setPrayerInProgressMode(true);
        ecranNoir.setPrayerName(currentPrayerName);
        ecranNoir.setTotalIqamaSeconds(remainingSeconds);
        ecranNoir.updateCountdown(remainingSeconds, false);

        iqamaCountdownTimer = new Timer(1000, e -> onPrayerDurationTick());
        iqamaCountdownTimer.start();
    }

    /**
     * Appelée chaque seconde pendant la durée de la prière (compteur 2 : 5 minutes sur écran noir).
     */
    private void onPrayerDurationTick() {
        remainingSeconds--;
        mainFrame.getBlackScreenPanel().updateCountdown(remainingSeconds, false);

        if (remainingSeconds <= 0) {
            finishPrayerSequence(); // la prière est terminée : retour automatique au tableau de bord
        }
    }

    /**
     * FIN DE LA PRIÈRE -> RETOUR AU TABLEAU DE BORD (DASHBOARD).
     */
    public void finishPrayerSequence() {
        if (currentState != AppState.PRAYER_IN_PROGRESS && currentState != AppState.BLACK_SCREEN) {
            return;
        }
        System.out.println("[PrayerStateController] Fin de la prière -> Retour au DASHBOARD");

        arreterMinuteurs();
        voiceDetector.stopListening();
        audioPlayer.stop();

        currentState = AppState.DASHBOARD;
        mainFrame.getBlackScreenPanel().setPrayerInProgressMode(false);
        mainFrame.showDashboard();
    }

    private void arreterMinuteurs() {
        if (iqamaCountdownTimer != null) {
            iqamaCountdownTimer.stop();
            iqamaCountdownTimer = null;
        }
        if (voiceFeedbackTimer != null) {
            voiceFeedbackTimer.stop();
            voiceFeedbackTimer = null;
        }
    }
}
