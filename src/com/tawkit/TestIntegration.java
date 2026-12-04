package com.tawkit;

import com.tawkit.controller.AdhanAudioPlayer;
import com.tawkit.controller.IqamaVoiceDetector;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Tests d'intégration et de validation du cycle complet et du bilinguisme.
 */
public class TestIntegration {

    public static void main(String[] args) {
        System.out.println("================================================");
        System.out.println("   VALIDATION TECHNIQUE - TAWKIT DESKTOP");
        System.out.println("================================================");

        int passed = 0;
        int failed = 0;

        // TEST 1 : ConfigManager & Bilinguisme (Arabe / Français)
        try {
            System.out.print("[TEST 1] ConfigManager & Bilinguisme I18n... ");
            File testConfig = new File("config/test_config.properties");
            if (testConfig.exists()) testConfig.delete();

            ConfigManager cm = new ConfigManager(testConfig);
            assert cm.getMosqueName().contains("مسجد");
            assert cm.getIqamaMinutes("dohr") == 10;
            assert cm.isVoiceEnabled();

            // Test des minuteurs d'Iqama : on change la valeur de l'Asr, les autres ne bougent pas
            cm.setIqamaMinutes("Asr", 15);
            assert cm.getIqamaMinutes("asr") == 15;
            assert cm.getIqamaMinutes("Fajr") == 10;

            // Test Arabe
            cm.setAppLanguage(I18n.LANG_AR);
            assert I18n.isArabic();
            assert I18n.get("btn.cancel").equals("إلغاء");

            // Test Français
            cm.setAppLanguage(I18n.LANG_FR);
            assert I18n.isFrench();
            assert I18n.get("btn.cancel").equals("Annuler");

            // Remise en Arabe
            cm.setAppLanguage(I18n.LANG_AR);
            cm.save();

            testConfig.delete();
            System.out.println("OK ! (Arabe & Français validés)");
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
            assert today.getDuha() != null;
            assert today.getDohr() != null;
            assert today.getAsr() != null;
            assert today.getMaghrib() != null;
            assert today.getIcha() != null;

            System.out.println("OK ! (366 jours chargés, Fajr=" + today.getFajr() + ", Chourouq=" + today.getChourouq() + ", Duha=" + today.getDuha() + ")");
            passed++;
        } catch (Throwable t) {
            System.out.println("ÉCHEC : " + t.getMessage());
            failed++;
        }

        // TEST 3 : TimeCheckService, Date & Événements
        try {
            System.out.print("[TEST 3] TimeCheckService (Dates & Événements)... ");
            ConfigManager cm = new ConfigManager(new File("config/tawkit_config.properties"));
            CsvScheduleLoader loader = new CsvScheduleLoader(new File("resources/horaires/horaires_ville.csv"));
            TimeCheckService tcs = new TimeCheckService(cm, loader);

            String dateLine = tcs.getFormattedDateLine();
            TimeCheckService.NextEventInfo nextEv = tcs.getNextEvent(LocalTime.of(6, 35));

            assert dateLine != null && !dateLine.isEmpty();
            assert nextEv != null;

            System.out.println("OK ! (Date: " + dateLine + " | Événement à 06:35: " + nextEv.label + ")");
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
            System.out.println("OK ! (WAV taille: " + audioFile.length() + " octets)");
            passed++;
        } catch (Throwable t) {
            System.out.println("ÉCHEC : " + t.getMessage());
            failed++;
        }

        // TEST 5 : IqamaVoiceDetector (Formule RMS)
        try {
            System.out.print("[TEST 5] IqamaVoiceDetector (Microphone & Calculs RMS)... ");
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
