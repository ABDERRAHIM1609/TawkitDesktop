package com.tawkit;

import com.formdev.flatlaf.FlatDarkLaf;
import com.tawkit.controller.AdhanAudioPlayer;
import com.tawkit.controller.IqamaVoiceDetector;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.MainFrame;

import java.io.File;
import javax.swing.SwingUtilities;

/**
 * Le point d'entrée du programme : c'est ici que tout démarre.
 * Main crée tous les objets, puis les relie entre eux.
 */
public class Main {

    public static void main(String[] args) {
        // Thème sombre (FlatLaf) pour les boutons, les listes, etc.
        FlatDarkLaf.setup();

        // Toute la création de l'interface se fait dans le thread Swing
        SwingUtilities.invokeLater(() -> demarrer());
    }

    private static void demarrer() {
        // 1. Le modèle : les paramètres, les horaires de prière, la surveillance de l'heure
        ConfigManager configManager = new ConfigManager(new File("config/tawkit_config.properties"));
        CsvScheduleLoader scheduleLoader = new CsvScheduleLoader(new File("resources/horaires", configManager.getCityCsv()));
        TimeCheckService timeCheckService = new TimeCheckService(configManager, scheduleLoader);

        // 2. La vue : la fenêtre plein écran
        MainFrame mainFrame = new MainFrame(configManager, scheduleLoader, timeCheckService);

        // 3. Le contrôleur : l'audio, le microphone et la machine à états
        AdhanAudioPlayer audioPlayer = new AdhanAudioPlayer(new File("resources/audio/adhan.wav"));
        IqamaVoiceDetector voiceDetector = new IqamaVoiceDetector();
        PrayerStateController stateController = new PrayerStateController(mainFrame, configManager, audioPlayer, voiceDetector);

        // 4. On relie les objets entre eux
        mainFrame.setPrayerStateController(stateController);       // la fenêtre connaît le contrôleur
        timeCheckService.setStateController(stateController);      // l'horloge dit au contrôleur quand lancer l'Adhan

        // 5. On démarre la surveillance de l'heure et on affiche la fenêtre
        timeCheckService.start();
        mainFrame.setVisible(true);

        System.out.println("Tawkit Desktop prêt. F12 : administration, Échap : quitter.");
    }
}
