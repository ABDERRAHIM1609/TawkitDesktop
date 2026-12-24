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
            assert cm.getPrayerDurationMinutes() == 5;
            cm.setPrayerDurationMinutes(7);
            assert cm.getPrayerDurationMinutes() == 7;
            assert cm.getRotationSeconds() == 10;
            cm.setRotationSeconds(15);
            assert cm.getRotationSeconds() == 15;
            assert cm.getQuranVerse().contains("|");
            assert cm.isVoiceEnabled();
            assert cm.getVoiceGuardSeconds() == 10;

            cm.setVoiceGuardSeconds(25);
            assert cm.getVoiceGuardSeconds() == 25;

            // Test des décalages manuels d'horaires de prière
            assert cm.getPrayerOffsetMinutes("Fajr") == 0;
            cm.setPrayerOffsetMinutes("Maghrib", 3);
            cm.setPrayerOffsetMinutes("Fajr", -2);
            DailyPrayerTimes base = new DailyPrayerTimes(
                    LocalTime.of(6, 14), LocalTime.of(7, 34), LocalTime.of(12, 50),
                    LocalTime.of(15, 30), LocalTime.of(17, 40), LocalTime.of(19, 10));
            DailyPrayerTimes ajuste = cm.applyPrayerOffsets(base);
            assert ajuste.getFajr().equals(LocalTime.of(6, 12));
            assert ajuste.getMaghrib().equals(LocalTime.of(17, 43));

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

        // TEST 2 : CsvScheduleLoader (CSV 366 jours + Tiznit / Al Hoceïma + support XML)
        try {
            System.out.print("[TEST 2] CsvScheduleLoader (CSV 366j + Tiznit/Al Hoceïma + XML)... ");
            File csvFile = new File("resources/horaires/horaires_ville.csv");
            CsvScheduleLoader loader = new CsvScheduleLoader(csvFile);
            assert loader.getLoadedDaysCount() == 366 : "Attendu 366 jours mais obtenu: " + loader.getLoadedDaysCount();

            CsvScheduleLoader tiznitLoader = new CsvScheduleLoader(new File("resources/horaires/horaires_tiznit.csv"));
            CsvScheduleLoader hoceimaLoader = new CsvScheduleLoader(new File("resources/horaires/horaires_alhoceima.csv"));
            assert tiznitLoader.getLoadedDaysCount() == 366;
            assert hoceimaLoader.getLoadedDaysCount() == 366;

            // Test d'un fichier XML mensuel déposé manuellement
            File xmlTest = new File("config/test_horaires_mois.xml");
            java.nio.file.Files.writeString(xmlTest.toPath(),
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<horaires ville=\"Tiznit\" mois=\"12\">\n"
                    + "  <jour day=\"23\"><fajr>06:58</fajr><chourouq>08:22</chourouq><dohr>13:34</dohr>"
                    + "<asr>16:12</asr><maghrib>18:33</maghrib><icha>19:52</icha></jour>\n"
                    + "</horaires>\n");
            CsvScheduleLoader xmlLoader = new CsvScheduleLoader(xmlTest);
            DailyPrayerTimes xmlDay = xmlLoader.getScheduleForDate(LocalDate.of(2026, 12, 23));
            xmlTest.delete();
            assert xmlDay.getFajr().equals(LocalTime.of(6, 58)) : "Lecture XML Fajr incorrecte";
            assert xmlDay.getMaghrib().equals(LocalTime.of(18, 33)) : "Lecture XML Maghrib incorrecte";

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

        // TEST 5 : IqamaVoiceDetector (Traitement du signal : Voix humaine vs Bruit parasite)
        try {
            System.out.print("[TEST 5] IqamaVoiceDetector (Filtre vocal 300-3400 Hz & Anti-choc)... ");
            IqamaVoiceDetector detector = new IqamaVoiceDetector();
            detector.setThreshold(1200);
            assert detector.getThreshold() == 1200;
            assert !detector.isListening();

            float sampleRate = 16000f;
            int nbEchantillons = 1600; // 100 ms à 16 kHz

            // A) Simulation d'un choc bref sur la table (pic fort pendant seulement 15 ms = 240 échantillons)
            byte[] chocBref = new byte[nbEchantillons * 2];
            for (int i = 0; i < 240; i++) {
                short val = (short) (9000 * Math.sin(2.0 * Math.PI * 500.0 * i / sampleRate));
                chocBref[2 * i] = (byte) (val & 0xFF);
                chocBref[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
            }
            IqamaVoiceDetector.SignalState etatChoc = detector.traiterTrancheAudio(chocBref, chocBref.length, sampleRate);
            assert etatChoc == IqamaVoiceDetector.SignalState.NOISE_IGNORED : "Un choc bref doit être ignoré : " + etatChoc;
            assert detector.getConfirmationPercent() == 0 : "Le score ne doit pas monter sur un choc";

            // B) Simulation d'un bourdonnement grave (50 Hz : clim / porte)
            detector.reinitialiserEtatAnalyse();
            byte[] bruitGrave = new byte[nbEchantillons * 2];
            for (int i = 0; i < nbEchantillons; i++) {
                short val = (short) (8000 * Math.sin(2.0 * Math.PI * 50.0 * i / sampleRate));
                bruitGrave[2 * i] = (byte) (val & 0xFF);
                bruitGrave[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
            }
            IqamaVoiceDetector.SignalState etatGrave = detector.traiterTrancheAudio(bruitGrave, bruitGrave.length, sampleRate);
            assert etatGrave != IqamaVoiceDetector.SignalState.VOICE_DETECTED : "Le bruit 50 Hz doit être filtré";
            assert detector.getConfirmationPercent() == 0;

            // C) Simulation d'un chuchotement fort près du micro (flux d'air turbulent non périodique)
            detector.reinitialiserEtatAnalyse();
            java.util.Random hasard = new java.util.Random(42);
            byte[] chuchotementFort = new byte[nbEchantillons * 2];
            for (int i = 0; i < nbEchantillons; i++) {
                short val = (short) (hasard.nextGaussian() * 4500);
                chuchotementFort[2 * i] = (byte) (val & 0xFF);
                chuchotementFort[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
            }
            for (int tranche = 0; tranche < 10; tranche++) {
                IqamaVoiceDetector.SignalState etatChuchotement =
                        detector.traiterTrancheAudio(chuchotementFort, chuchotementFort.length, sampleRate);
                assert etatChuchotement == IqamaVoiceDetector.SignalState.NOISE_IGNORED
                        : "Un chuchotement doit être rejeté : " + etatChuchotement;
            }
            assert detector.getConfirmationPercent() == 0 : "Un chuchotement ne doit jamais faire monter le score";

            // D) Simulation d'une Iqama réaliste AVEC pause de respiration de 1,8 s après "Allahu Akbar"
            detector.reinitialiserEtatAnalyse();
            byte[] voixSoutenue = new byte[nbEchantillons * 2];
            byte[] silencePause = new byte[nbEchantillons * 2];
            for (int i = 0; i < nbEchantillons; i++) {
                double t = i / (double) sampleRate;
                double ondeVocale = 3200 * Math.sin(2.0 * Math.PI * 150.0 * t)
                                  + 2400 * Math.sin(2.0 * Math.PI * 300.0 * t)
                                  + 1600 * Math.sin(2.0 * Math.PI * 600.0 * t);
                short val = (short) ondeVocale;
                voixSoutenue[2 * i] = (byte) (val & 0xFF);
                voixSoutenue[2 * i + 1] = (byte) ((val >> 8) & 0xFF);
            }
            // 1) "Allahu Akbar" (0,8 s = 8 tranches) -> monte à 50 %
            for (int tranche = 0; tranche < 8; tranche++) {
                IqamaVoiceDetector.SignalState etatVoix = detector.traiterTrancheAudio(voixSoutenue, voixSoutenue.length, sampleRate);
                assert etatVoix == IqamaVoiceDetector.SignalState.VOICE_DETECTED : "La voix voisée doit être détectée";
            }
            int pctApresTakbir = detector.getConfirmationPercent();
            assert pctApresTakbir == 50 : "Attendu 50% après premier Takbir mais obtenu " + pctApresTakbir;

            // 2) Pause naturelle de 1,8 s (18 tranches de silence) -> le % NE DOIT PAS BAISSER !
            for (int tranche = 0; tranche < 18; tranche++) {
                detector.traiterTrancheAudio(silencePause, silencePause.length, sampleRate);
            }
            assert detector.getConfirmationPercent() == pctApresTakbir
                    : "Le % ne doit pas baisser pendant la pause de l'Iqama : " + detector.getConfirmationPercent();

            // 3) Suite de l'Iqama (0,8 s = 8 tranches) -> repart de 50 % et atteint 100 %
            for (int tranche = 0; tranche < 8; tranche++) {
                detector.traiterTrancheAudio(voixSoutenue, voixSoutenue.length, sampleRate);
            }
            assert detector.getConfirmationPercent() == 100 : "Attendu 100% mais obtenu " + detector.getConfirmationPercent();

            // E) Mot isolé (0,4 s) suivi d'un long silence (> 2,5 s) -> doit redescendre à 0 %
            detector.reinitialiserEtatAnalyse();
            for (int tranche = 0; tranche < 4; tranche++) {
                detector.traiterTrancheAudio(voixSoutenue, voixSoutenue.length, sampleRate);
            }
            assert detector.getConfirmationPercent() == 25;
            for (int tranche = 0; tranche < 40; tranche++) { // 4,0 secondes de silence
                detector.traiterTrancheAudio(silencePause, silencePause.length, sampleRate);
            }
            assert detector.getConfirmationPercent() == 0 : "Après un long silence, le score doit revenir à 0%";

            System.out.println("OK ! (Choc rejeté, Chuchotement ignoré, Pauses d'Iqama mémorisées, Voix confirmée à 100%)");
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
