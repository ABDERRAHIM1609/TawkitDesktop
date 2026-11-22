package com.tawkit.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.chrono.HijrahChronology;
import java.time.chrono.HijrahDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import javax.swing.Timer;

/**
 * Service de détection de l'heure et du calendrier hégirien / grégorien.
 * Géré par le Membre 1.
 */
public class TimeCheckService {

    public interface PrayerTimeListener {
        void onPrayerTimeReached(String prayerName);
        void onNextPrayerChanged(String nextPrayerName, LocalTime nextPrayerTime);
        void onScheduleUpdated(DailyPrayerTimes todayTimes);
    }

    private final ConfigManager configManager;
    private final CsvScheduleLoader scheduleLoader;
    private final List<PrayerTimeListener> listeners = new CopyOnWriteArrayList<>();

    private DailyPrayerTimes todayTimes;
    private LocalDate currentDate;
    private String currentNextPrayer = "";
    private String lastTriggeredPrayer = null;
    private int lastTriggeredMinute = -1;

    private Timer tickerTimer;

    public TimeCheckService(ConfigManager configManager, CsvScheduleLoader scheduleLoader) {
        this.configManager = configManager;
        this.scheduleLoader = scheduleLoader;
        this.currentDate = LocalDate.now();
        refreshTodayTimes();
    }

    /**
     * Démarre la vérification seconde par seconde.
     */
    public void start() {
        if (tickerTimer != null && tickerTimer.isRunning()) {
            return;
        }

        tickerTimer = new Timer(1000, e -> checkCurrentTime(LocalTime.now()));
        tickerTimer.setInitialDelay(0);
        tickerTimer.start();
        System.out.println("[TimeCheckService] Surveillance temporelle démarrée.");
    }

    public void stop() {
        if (tickerTimer != null) {
            tickerTimer.stop();
        }
    }

    public synchronized void refreshTodayTimes() {
        this.currentDate = LocalDate.now();
        this.todayTimes = scheduleLoader.getTodaySchedule();
        System.out.println("[TimeCheckService] Horaires du jour chargés : " + todayTimes);
        for (PrayerTimeListener l : listeners) {
            l.onScheduleUpdated(todayTimes);
        }
        updateNextPrayer(LocalTime.now());
    }

    /**
     * Méthode clé appelée par le Membre 2 : MainFrame.
     */
    public DailyPrayerTimes getTodayTimes() {
        if (todayTimes == null) {
            refreshTodayTimes();
        }
        return todayTimes;
    }

    /**
     * Vérifie chaque seconde l'heure actuelle par rapport aux 5 prières obligatoires.
     */
    public void checkCurrentTime(LocalTime now) {
        // 1. Détection du passage à minuit
        LocalDate today = LocalDate.now();
        if (!today.equals(currentDate)) {
            currentDate = today;
            refreshTodayTimes();
        }

        // 2. Calcul et notification de la prochaine prière
        updateNextPrayer(now);

        // 3. Déclenchement de l'Adhan à la seconde 00 de l'heure exacte d'une prière obligatoire
        if (todayTimes == null) return;

        int currentMinuteOfDay = now.getHour() * 60 + now.getMinute();

        // Réinitialiser le verrou de déclenchement si on a changé de minute
        if (currentMinuteOfDay != lastTriggeredMinute) {
            lastTriggeredPrayer = null;
        }

        for (String prayer : DailyPrayerTimes.MANDATORY_NAMES) {
            LocalTime prayerTime = todayTimes.getTime(prayer);
            if (prayerTime != null) {
                // Déclenche à la seconde 00 si les heures et minutes correspondent
                boolean isExactMinute = (now.getHour() == prayerTime.getHour() && now.getMinute() == prayerTime.getMinute());
                boolean isSecondZero = (now.getSecond() == 0);

                if (isExactMinute && isSecondZero && !prayer.equalsIgnoreCase(lastTriggeredPrayer)) {
                    lastTriggeredPrayer = prayer;
                    lastTriggeredMinute = currentMinuteOfDay;
                    System.out.println("[TimeCheckService] *** HEURE DE PRIÈRE ATTEINTE : " + prayer + " à " + now + " ***");
                    notifyPrayerReached(prayer);
                    break;
                }
            }
        }
    }

    /**
     * Détermine la prochaine prière du jour (ou Fajr du lendemain).
     */
    public String updateNextPrayer(LocalTime now) {
        if (todayTimes == null) return DailyPrayerTimes.FAJR;

        String nextPrayer = null;
        LocalTime nextTime = null;

        // Ordre chronologique des 6 horaires : Fajr, Chourouq, Dohr, Asr, Maghrib, Icha
        for (String prayer : DailyPrayerTimes.ALL_NAMES) {
            LocalTime t = todayTimes.getTime(prayer);
            if (t != null && now.isBefore(t)) {
                nextPrayer = prayer;
                nextTime = t;
                break;
            }
        }

        // Si toutes les prières de la journée sont passées, la prochaine est le Fajr de demain
        if (nextPrayer == null) {
            nextPrayer = DailyPrayerTimes.FAJR;
            nextTime = todayTimes.getFajr();
        }

        if (!nextPrayer.equals(currentNextPrayer)) {
            currentNextPrayer = nextPrayer;
            for (PrayerTimeListener l : listeners) {
                l.onNextPrayerChanged(nextPrayer, nextTime);
            }
        }

        return nextPrayer;
    }

    public String getCurrentNextPrayer() {
        return currentNextPrayer;
    }

    /**
     * Calcule la date hégirienne formatée avec le décalage configuré.
     */
    public String getFormattedHijriDate() {
        int adjustment = configManager.getHijriAdjustment();
        HijrahDate hijrahDate = HijrahDate.now();
        if (adjustment != 0) {
            hijrahDate = hijrahDate.plus(adjustment, ChronoUnit.DAYS);
        }

        int day = hijrahDate.get(java.time.temporal.ChronoField.DAY_OF_MONTH);
        int month = hijrahDate.get(java.time.temporal.ChronoField.MONTH_OF_YEAR);
        int year = hijrahDate.get(java.time.temporal.ChronoField.YEAR);

        String monthName = getHijriMonthName(month);
        return String.format("%d %s %d AH", day, monthName, year);
    }

    /**
     * Noms des mois hégiriens en français/arabe.
     */
    public static String getHijriMonthName(int month) {
        return switch (month) {
            case 1 -> "Mouharram";
            case 2 -> "Safar";
            case 3 -> "Rabi' al-Awwal";
            case 4 -> "Rabi' ath-Thani";
            case 5 -> "Joumada al-Oula";
            case 6 -> "Joumada ath-Thania";
            case 7 -> "Rajab";
            case 8 -> "Cha'bane";
            case 9 -> "Ramadan";
            case 10 -> "Chawwal";
            case 11 -> "Dhou al-Qi'da";
            case 12 -> "Dhou al-Hijja";
            default -> "Mois " + month;
        };
    }

    /**
     * Date grégorienne en français.
     */
    public String getFormattedGregorianDate() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);
        String formatted = LocalDate.now().format(formatter);
        // Mettre la première lettre en majuscule (ex: "Dimanche 22 novembre 2026")
        return formatted.substring(0, 1).toUpperCase(Locale.FRENCH) + formatted.substring(1);
    }

    public void addListener(PrayerTimeListener listener) {
        listeners.add(listener);
    }

    public void removeListener(PrayerTimeListener listener) {
        listeners.remove(listener);
    }

    private void notifyPrayerReached(String prayerName) {
        for (PrayerTimeListener l : listeners) {
            l.onPrayerTimeReached(prayerName);
        }
    }
}
