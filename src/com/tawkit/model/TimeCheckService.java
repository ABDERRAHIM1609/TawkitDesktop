package com.tawkit.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.chrono.HijrahChronology;
import java.time.chrono.HijrahDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.Timer;

/**
 * Service de détection de l'heure, calendrier bilingue (Arabe / Grégorien)
 * et calcul du compte à rebours vers le prochain événement (Prière ou Chourouq).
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
        LocalDate today = LocalDate.now();
        if (!today.equals(currentDate)) {
            currentDate = today;
            refreshTodayTimes();
        }

        updateNextPrayer(now);

        if (todayTimes == null) return;

        int currentMinuteOfDay = now.getHour() * 60 + now.getMinute();

        if (currentMinuteOfDay != lastTriggeredMinute) {
            lastTriggeredPrayer = null;
        }

        for (String prayer : DailyPrayerTimes.MANDATORY_NAMES) {
            LocalTime prayerTime = todayTimes.getTime(prayer);
            if (prayerTime != null) {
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
     * Détermine la prochaine prière obligatoire du jour (ou Fajr du lendemain).
     */
    public String updateNextPrayer(LocalTime now) {
        if (todayTimes == null) return DailyPrayerTimes.FAJR;

        String nextPrayer = null;
        LocalTime nextTime = null;

        for (String prayer : DailyPrayerTimes.MANDATORY_NAMES) {
            LocalTime t = todayTimes.getTime(prayer);
            if (t != null && now.isBefore(t)) {
                nextPrayer = prayer;
                nextTime = t;
                break;
            }
        }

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
     * Détermine le tout prochain événement (Prière ou Lever du soleil / Chourouq)
     * pour le widget de compte à rebours circulaire en haut à droite.
     */
    public record NextEventInfo(String name, String arabicLabel, LocalTime targetTime, long remainingSeconds) {}

    public NextEventInfo getNextEvent(LocalTime now) {
        if (todayTimes == null) {
            return new NextEventInfo("Fajr", "المتبقي لصلاة الفجر", LocalTime.of(5, 30), 0);
        }

        // Chronologie complète de la journée : Fajr, Chourouq, Dohr, Asr, Maghrib, Icha
        String[] sequence = {
                DailyPrayerTimes.FAJR,
                DailyPrayerTimes.CHOUROUQ,
                DailyPrayerTimes.DOHR,
                DailyPrayerTimes.ASR,
                DailyPrayerTimes.MAGHRIB,
                DailyPrayerTimes.ICHA
        };

        for (String ev : sequence) {
            LocalTime t = todayTimes.getTime(ev);
            if (t != null && now.isBefore(t)) {
                String label;
                if (I18n.isFrench()) {
                    label = switch (ev) {
                        case DailyPrayerTimes.CHOUROUQ -> "Temps restant : Shuruq";
                        case DailyPrayerTimes.FAJR -> "Temps restant : Fajr";
                        case DailyPrayerTimes.DOHR -> "Temps restant : Dohr";
                        case DailyPrayerTimes.ASR -> "Temps restant : Asr";
                        case DailyPrayerTimes.MAGHRIB -> "Temps restant : Maghrib";
                        case DailyPrayerTimes.ICHA -> "Temps restant : Icha";
                        default -> "Prochaine prière";
                    };
                } else {
                    label = switch (ev) {
                        case DailyPrayerTimes.CHOUROUQ -> "المتبقي لشروق";
                        case DailyPrayerTimes.FAJR -> "المتبقي لصلاة الفجر";
                        case DailyPrayerTimes.DOHR -> "المتبقي لصلاة الظهر";
                        case DailyPrayerTimes.ASR -> "المتبقي لصلاة العصر";
                        case DailyPrayerTimes.MAGHRIB -> "المتبقي لصلاة المغرب";
                        case DailyPrayerTimes.ICHA -> "المتبقي لصلاة العشاء";
                        default -> "المتبقي للصلاة";
                    };
                }
                long secs = Duration.between(now, t).getSeconds();
                return new NextEventInfo(ev, label, t, secs);
            }
        }

        // Après l'Icha, le prochain événement est le Fajr du lendemain
        LocalTime fajrTime = todayTimes.getFajr();
        long secsUntilMidnight = Duration.between(now, LocalTime.MAX).getSeconds() + 1;
        long secsFromMidnight = Duration.between(LocalTime.MIN, fajrTime).getSeconds();
        long totalSecs = secsUntilMidnight + secsFromMidnight;
        String fajrLabel = I18n.isFrench() ? "Temps restant : Fajr" : "المتبقي لصلاة الفجر";
        return new NextEventInfo(DailyPrayerTimes.FAJR, fajrLabel, fajrTime, totalSecs);
    }

    /**
     * Retourne le jour de la semaine en arabe (ex: الأربعاء).
     */
    public String getArabicDayOfWeek() {
        int dayOfWeek = LocalDate.now().getDayOfWeek().getValue(); // 1=Lundi, 7=Dimanche
        return switch (dayOfWeek) {
            case 1 -> "الإثنين";
            case 2 -> "الثلاثاء";
            case 3 -> "الأربعاء";
            case 4 -> "الخميس";
            case 5 -> "الجمعة";
            case 6 -> "السبت";
            case 7 -> "الأحد";
            default -> "";
        };
    }

    /**
     * Retourne le nom du mois hégirien en arabe.
     */
    public static String getArabicHijriMonthName(int month) {
        return switch (month) {
            case 1 -> "محرم";
            case 2 -> "صفر";
            case 3 -> "ربيع الأول";
            case 4 -> "ربيع الثاني";
            case 5 -> "جمادى الأولى";
            case 6 -> "جمادى الآخرة";
            case 7 -> "رجب";
            case 8 -> "شعبان";
            case 9 -> "رمضان";
            case 10 -> "شوال";
            case 11 -> "ذو القعدة";
            case 12 -> "ذو الحجة";
            default -> "شهر " + month;
        };
    }

    /**
     * Retourne la ligne complète de date bilingue identique à la photo :
     * "الأربعاء 9 شعبان 1447  •  2026 / 01 / 28"
     */
    public String getFullArabicDateLine() {
        int adjustment = configManager.getHijriAdjustment();
        HijrahDate hijrahDate = HijrahDate.now();
        if (adjustment != 0) {
            hijrahDate = hijrahDate.plus(adjustment, ChronoUnit.DAYS);
        }

        int hDay = hijrahDate.get(ChronoField.DAY_OF_MONTH);
        int hMonth = hijrahDate.get(ChronoField.MONTH_OF_YEAR);
        int hYear = hijrahDate.get(ChronoField.YEAR);

        String arabicDay = getArabicDayOfWeek();
        String arabicMonth = getArabicHijriMonthName(hMonth);

        LocalDate now = LocalDate.now();
        String gregorianStr = String.format("%04d / %02d / %02d", now.getYear(), now.getMonthValue(), now.getDayOfMonth());

        return String.format("%s %d %s %d  •  %s", arabicDay, hDay, arabicMonth, hYear, gregorianStr);
    }

    /**
     * Retourne la ligne de date selon la langue active (Arabe ou Français).
     */
    public String getFormattedDateLine() {
        if (I18n.isFrench()) {
            return getFormattedGregorianDate() + "  •  " + getFormattedHijriDateFrench();
        }
        return getFullArabicDateLine();
    }

    public String getFormattedHijriDateFrench() {
        int adjustment = configManager.getHijriAdjustment();
        HijrahDate hijrahDate = HijrahDate.now();
        if (adjustment != 0) {
            hijrahDate = hijrahDate.plus(adjustment, ChronoUnit.DAYS);
        }

        int hDay = hijrahDate.get(ChronoField.DAY_OF_MONTH);
        int hMonth = hijrahDate.get(ChronoField.MONTH_OF_YEAR);
        int hYear = hijrahDate.get(ChronoField.YEAR);

        String monthName = switch (hMonth) {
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
            default -> "Mois " + hMonth;
        };

        return String.format("%d %s %d AH", hDay, monthName, hYear);
    }

    /**
     * Retourne صباحاً ou مساءً selon l'heure.
     */
    public static String getAmPmLabel(LocalTime time) {
        if (I18n.isFrench()) {
            return (time.getHour() < 12) ? "Matin" : "Soir";
        }
        return (time.getHour() < 12) ? "صباحاً" : "مساءً";
    }

    public static String getArabicAmPm(LocalTime time) {
        return getAmPmLabel(time);
    }

    public String getFormattedHijriDate() {
        return getFullArabicDateLine();
    }

    public String getFormattedGregorianDate() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);
        String formatted = LocalDate.now().format(formatter);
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
