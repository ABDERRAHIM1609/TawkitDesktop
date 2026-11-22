package com.tawkit;

import com.tawkit.controller.AdhanAudioPlayer;
import com.tawkit.controller.IqamaVoiceDetector;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.MainFrame;

import java.io.File;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Point d'entrée principal de l'application Tawkit Desktop.
 * Relie les composants développés par les 3 membres selon le contrat d'intégration.
 */
public class Main {

    public static void main(String[] args) {
        // Appliquer le thème sombre FlatLaf si disponible sur le classpath, sinon Look & Feel sombre adapté
        setupDarkTheme();

        SwingUtilities.invokeLater(() -> {
            try {
                System.out.println("==================================================");
                System.out.println("   Démarrage de Tawkit Desktop (Affichage Mosquée)");
                System.out.println("==================================================");

                // 1. Initialisation MEMBRE 1 : Modèle & Paramètres
                ConfigManager configManager = new ConfigManager(new File("config/tawkit_config.properties"));

                String csvFileName = configManager.getCityCsv();
                File csvFile = new File("resources/horaires", csvFileName);
                CsvScheduleLoader scheduleLoader = new CsvScheduleLoader(csvFile);

                TimeCheckService timeCheckService = new TimeCheckService(configManager, scheduleLoader);

                // 2. Initialisation MEMBRE 2 : Vue Plein Écran
                MainFrame mainFrame = new MainFrame(configManager, scheduleLoader, timeCheckService);

                // 3. Initialisation MEMBRE 3 : Audio, Micro & Contrôleur d'états
                AdhanAudioPlayer audioPlayer = new AdhanAudioPlayer(new File("resources/audio/adhan.wav"));
                IqamaVoiceDetector voiceDetector = new IqamaVoiceDetector();
                voiceDetector.setThreshold(configManager.getVoiceThreshold());

                PrayerStateController stateController = new PrayerStateController(
                        mainFrame, configManager, audioPlayer, voiceDetector
                );

                // 4. Branchement des liaisons du Contrat d'Intégration
                mainFrame.setPrayerStateController(stateController);

                // Membre 1 (TimeCheckService) appelle stateController.startAdhanSequence("dohr")
                timeCheckService.addListener(new TimeCheckService.PrayerTimeListener() {
                    @Override
                    public void onPrayerTimeReached(String prayerName) {
                        stateController.startAdhanSequence(prayerName);
                    }

                    @Override
                    public void onNextPrayerChanged(String nextPrayerName, java.time.LocalTime nextPrayerTime) {
                        // Géré directement dans MainFrame
                    }

                    @Override
                    public void onScheduleUpdated(DailyPrayerTimes todayTimes) {
                        // Géré directement dans MainFrame
                    }
                });

                // Démarre la vérification temps réel
                timeCheckService.start();

                // 5. Affichage de l'interface plein écran
                mainFrame.setVisible(true);

                System.out.println("[Main] Application prête. Appuyez sur F12 pour l'Administration, ECHAP pour quitter.");

            } catch (Exception e) {
                System.err.println("[Main] Erreur critique au démarrage : " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    /**
     * Tente de charger FlatLaf Dark si présent, ou configure un thème moderne.
     */
    private static void setupDarkTheme() {
        try {
            // Tenter le chargement dynamique de FlatLaf Dark
            Class<?> flatDarkLaf = Class.forName("com.formdev.flatlaf.FlatDarkLaf");
            UIManager.setLookAndFeel((javax.swing.LookAndFeel) flatDarkLaf.getDeclaredConstructor().newInstance());
            System.out.println("[Main] Thème FlatDarkLaf appliqué avec succès.");
        } catch (Exception e) {
            // Repli sur le look and feel système avec réglages élégants
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
        }
    }
}
