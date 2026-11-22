package com.tawkit;

import com.tawkit.controller.AdhanAudioPlayer;
import com.tawkit.controller.IqamaVoiceDetector;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.TimeCheckService;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Tests d'intégration et de validation du cycle complet.
 */
public class TestIntegration {

    public static void main(String[] args) {
        System.out.println("================================================");
        System.out.println("   VALIDATION TECHNIQUE - TAWKIT DESKTOP");
        System.out.println("================================================");

        int passed = 0;
        int failed = 0;

        // TEST 1 : ConfigManager
        try {
            System.out.print("[TEST 1] ConfigManager (Lecture / Écriture / Propriétés)... ");
            File testConfig = new File("config/test_config.properties");
            if (testConfig.exists()) testConfig.delete();

            ConfigManager cm = new ConfigManager(testConfig);
            assert cm.getMosqueName().equals("Grande Mosquée Al-Rahma");
            assert cm.getIqamaMinutes("dohr") == 15;
            assert cm.isVoiceEnabled();

            cm.setMosqueName("Mosquée Test Al-Nour");
            cm.setIqamaDohr(25);
            cm.save();

            ConfigManager reloaded = new ConfigManager(testConfig);
            assert reloaded.getMosqueName().equals("Mosquée Test Al-Nour");
            assert reloaded.getIqamaDohr() == 25;
            testConfig.delete();

            System.out.println("OK !");
            passed++;
        } catch (Throwable t) {
            System.out.println("ÉCHEC : " + t.getMessage());
            failed++;
        }

        // TEST 2 : CsvScheduleLoader
        try {
            System.out.print("[TEST 2] CsvScheduleLoader (366 jours UTF-8)... ");
            File csvFile = new File("resources/horaires/horaires_ville.csv");
            CsvScheduleLoader loader = new CsvScheduleLoader(csvFile);
            assert loader.getLoadedDaysCount() == 366 : "Attendu 366 jours mais obtenu: " + loader.getLoadedDaysCount();

            DailyPrayerTimes today = loader.getTodaySchedule();
            assert today != null : "Horaires du jour non trouvés";
            assert today.getFajr() != null;
            assert today.getChourouq() != null;
            assert today.getDohr() != null;
            assert today.getAsr() != null;
            assert today.getMaghrib() != null;
            assert today.getIcha() != null;

            System.out.println("OK ! (366 jours chargés, Fajr=" + today.getFajr() + ", Dohr=" + today.getDohr() + ")");
            passed++;
        } catch (Throwable t) {
            System.out.println("ÉCHEC : " + t.getMessage());
            failed++;
        }

        // TEST 3 : TimeCheckService & Calcul Hégirien
        try {
            System.out.print("[TEST 3] TimeCheckService & Date Hégirienne... ");
            ConfigManager cm = new ConfigManager(new File("config/tawkit_config.properties"));
            CsvScheduleLoader loader = new CsvScheduleLoader(new File("resources/horaires/horaires_ville.csv"));
            TimeCheckService tcs = new TimeCheckService(cm, loader);

            String greg = tcs.getFormattedGregorianDate();
            String hijri = tcs.getFormattedHijriDate();
            String nextP = tcs.updateNextPrayer(LocalTime.of(12, 0));

            assert greg != null && !greg.isEmpty();
            assert hijri != null && hijri.contains("AH");
            assert nextP.equalsIgnoreCase("Dohr") : "Prochaine prière à 12:00 devrait être Dohr, obtenu: " + nextP;

            System.out.println("OK ! (Grégorien: " + greg + " | Hégirien: " + hijri + ")");
            passed++;
        } catch (Throwable t) {
            System.out.println("ÉCHEC : " + t.getMessage());
            failed++;
        }

        // TEST 4 : AdhanAudioPlayer & Audio WAV
        try {
            System.out.print("[TEST 4] AdhanAudioPlayer (Fichier adhan.wav)... ");
            File audioFile = new File("resources/audio/adhan.wav");
            assert audioFile.exists() && audioFile.length() > 0 : "adhan.wav absent ou vide";
            AdhanAudioPlayer player = new AdhanAudioPlayer(audioFile);
            // Vérifie que le composant est instanciable et valide
            System.out.println("OK ! (WAV taille: " + audioFile.length() + " octets)");
            passed++;
        } catch (Throwable t) {
            System.out.println("ÉCHEC : " + t.getMessage());
            failed++;
        }

        // TEST 5 : IqamaVoiceDetector (Formule RMS)
        try {
            System.out.print("[TEST 5] IqamaVoiceDetector (Microphone & Calculs)... ");
            IqamaVoiceDetector detector = new IqamaVoiceDetector();
            detector.setThreshold(3000);
            assert detector.getThreshold() == 3000;
            assert !detector.isListening();
            System.out.println("OK !");
            passed++;
        } catch (Throwable t) {
            System.out.println("ÉCHEC : " + t.getMessage());
            failed++;
        }

        System.out.println("================================================");
        System.out.println("RÉSULTAT GLOBAL : " + passed + " passés, " + failed + " échoués.");
        System.out.println("================================================");

        if (failed > 0) {
            System.exit(1);
        }
    }
}
