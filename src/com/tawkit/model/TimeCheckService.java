package com.tawkit.model;

import com.tawkit.controller.PrayerStateController;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.chrono.HijrahDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import javax.swing.Timer;

/**
 * Surveille l'heure : chaque seconde, elle vérifie si une prière commence.
 * Si c'est le cas, elle prévient le PrayerStateController qui lance l'Adhan.
 *
 * Elle fournit aussi à l'écran : les horaires du jour, la prochaine prière,
 * le temps restant et la date (grégorienne + hégirienne).
 */
public class TimeCheckService {

    /**
     * Le prochain événement de la journée (une prière ou le lever du soleil).
     */
    public static class NextEventInfo {
        public final String name;            // ex : "Dohr"
        public final String label;           // ex : "Temps restant : Dohr"
        public final long remainingSeconds;  // nombre de secondes avant l'événement

        public NextEventInfo(String name, String label, long remainingSeconds) {
            this.name = name;
            this.label = label;
            this.remainingSeconds = remainingSeconds;
        }
    }

    // Les 6 événements de la journée, dans l'ordre, avec leur texte "temps restant"
    private static final String[] EVENEMENTS = {
        DailyPrayerTimes.FAJR, DailyPrayerTimes.CHOUROUQ, DailyPrayerTimes.DOHR,
        DailyPrayerTimes.ASR, DailyPrayerTimes.MAGHRIB, DailyPrayerTimes.ICHA
    };
    private static final String[] LABELS_AR = {
        "المتبقي لصلاة الفجر", "المتبقي لشروق", "المتبقي لصلاة الظهر",
        "المتبقي لصلاة العصر", "المتبقي لصلاة المغرب", "المتبقي لصلاة العشاء"
    };
    private static final String[] LABELS_FR = {
        "Temps restant : Fajr", "Temps restant : Shuruq", "Temps restant : Dohr",
        "Temps restant : Asr", "Temps restant : Maghrib", "Temps restant : Icha"
    };

    // Noms pour afficher la date (le premier jour de la liste est le lundi)
    private static final String[] JOURS_AR = { "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد" };
    private static final String[] MOIS_HIJRI_AR = {
        "محرم", "صفر", "ربيع الأول", "ربيع الثاني", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };
    private static final String[] MOIS_HIJRI_FR = {
        "Mouharram", "Safar", "Rabi' al-Awwal", "Rabi' ath-Thani", "Joumada al-Oula", "Joumada ath-Thania",
        "Rajab", "Cha'bane", "Ramadan", "Chawwal", "Dhou al-Qi'da", "Dhou al-Hijja"
    };

    private final ConfigManager configManager;
    private final CsvScheduleLoader scheduleLoader;
    private PrayerStateController stateController; // à qui on dit "lance l'Adhan !"

    private DailyPrayerTimes todayTimes;
    private LocalDate currentDate;
    private String dernierDeclenchement = ""; // pour ne pas lancer deux fois l'Adhan dans la même minute

    public TimeCheckService(ConfigManager configManager, CsvScheduleLoader scheduleLoader) {
        this.configManager = configManager;
        this.scheduleLoader = scheduleLoader;
        refreshTodayTimes();
    }

    /**
     * Indique quel contrôleur doit lancer l'Adhan (appelé une fois, dans Main).
     */
    public void setStateController(PrayerStateController stateController) {
        this.stateController = stateController;
    }

    /**
     * Démarre la surveillance : toutes les secondes, on regarde l'heure.
     */
    public void start() {
        Timer minuteur = new Timer(1000, e -> checkCurrentTime(LocalTime.now()));
        minuteur.setInitialDelay(0);
        minuteur.start();
    }

    /**
     * (Re)charge les horaires d'aujourd'hui depuis le fichier CSV/XML et applique les décalages manuels.
     */
    public void refreshTodayTimes() {
        currentDate = LocalDate.now();
        todayTimes = configManager.applyPrayerOffsets(scheduleLoader.getTodaySchedule());
        dernierDeclenchement = "";
    }

    public DailyPrayerTimes getTodayTimes() {
        return todayTimes;
    }

    /**
     * Vérifie si une des 5 prières obligatoires commence maintenant.
     * Appelée chaque seconde.
     */
    public void checkCurrentTime(LocalTime now) {
        // Si on a passé minuit, on charge les horaires du nouveau jour
        if (!LocalDate.now().equals(currentDate)) {
            refreshTodayTimes();
        }

        // On déclenche seulement dans les 5 premières secondes de la minute de la prière.
        // (Pas uniquement à la seconde 00 : si le minuteur a une petite seconde de retard,
        // on ne veut pas rater l'Adhan.)
        if (now.getSecond() >= 5) {
            return;
        }

        for (String prayer : DailyPrayerTimes.MANDATORY_NAMES) {
            LocalTime heurePriere = todayTimes.getTime(prayer);
            boolean memeMinute = (now.getHour() == heurePriere.getHour() && now.getMinute() == heurePriere.getMinute());
            String cle = LocalDate.now() + " " + prayer; // ex : "2026-12-04 Dohr"

            if (memeMinute && !cle.equals(dernierDeclenchement)) {
                dernierDeclenchement = cle;
                System.out.println("[TimeCheckService] Heure de prière atteinte : " + prayer);
                if (stateController != null) {
                    stateController.startAdhanSequence(prayer);
                }
                return;
            }
        }
    }

    /**
     * La prochaine prière obligatoire (ou Fajr si toutes les prières du jour sont passées).
     */
    public String getCurrentNextPrayer() {
        LocalTime now = LocalTime.now();
        for (String prayer : DailyPrayerTimes.MANDATORY_NAMES) {
            if (now.isBefore(todayTimes.getTime(prayer))) {
                return prayer;
            }
        }
        return DailyPrayerTimes.FAJR;
    }

    /**
     * Le prochain événement (prière ou lever du soleil) et le temps qu'il reste.
     * Sert au compte à rebours circulaire en haut à droite de l'écran.
     */
    public NextEventInfo getNextEvent(LocalTime now) {
        for (int i = 0; i < EVENEMENTS.length; i++) {
            LocalTime heure = todayTimes.getTime(EVENEMENTS[i]);
            if (now.isBefore(heure)) {
                long secondes = Duration.between(now, heure).getSeconds();
                return new NextEventInfo(EVENEMENTS[i], getLabel(i), secondes);
            }
        }

        // Toutes les heures du jour sont passées : le prochain événement est le Fajr de demain.
        // Temps restant = (secondes jusqu'à minuit) + (secondes de minuit jusqu'au Fajr)
        long secondesJusquaMinuit = 24 * 3600 - now.toSecondOfDay();
        long secondesFajr = todayTimes.getFajr().toSecondOfDay();
        return new NextEventInfo(DailyPrayerTimes.FAJR, getLabel(0), secondesJusquaMinuit + secondesFajr);
    }

    private String getLabel(int index) {
        return I18n.isFrench() ? LABELS_FR[index] : LABELS_AR[index];
    }

    // ================= Dates =================

    /**
     * La ligne de date affichée en haut de l'écran, selon la langue.
     * Arabe :    الجمعة 24 جمادى الآخرة 1448  •  2026 / 12 / 04
     * Français : Vendredi 4 décembre 2026  •  24 Joumada ath-Thania 1448 AH
     */
    public String getFormattedDateLine() {
        HijrahDate dateHijri = HijrahDate.now().plus(configManager.getHijriAdjustment(), ChronoUnit.DAYS);
        int jour = dateHijri.get(ChronoField.DAY_OF_MONTH);
        int mois = dateHijri.get(ChronoField.MONTH_OF_YEAR);
        int annee = dateHijri.get(ChronoField.YEAR);

        if (I18n.isFrench()) {
            return getGregorianDateFrench() + "  •  " + String.format("%d %s %d AH", jour, MOIS_HIJRI_FR[mois - 1], annee);
        }

        LocalDate aujourdhui = LocalDate.now();
        String jourSemaine = JOURS_AR[aujourdhui.getDayOfWeek().getValue() - 1]; // 1 = lundi ... 7 = dimanche
        String dateGregorienne = String.format("%04d / %02d / %02d",
                aujourdhui.getYear(), aujourdhui.getMonthValue(), aujourdhui.getDayOfMonth());
        return String.format("%s %d %s %d  •  %s", jourSemaine, jour, MOIS_HIJRI_AR[mois - 1], annee, dateGregorienne);
    }

    /**
     * La date grégorienne en français, avec une majuscule : "Vendredi 4 décembre 2026".
     */
    private String getGregorianDateFrench() {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);
        String texte = LocalDate.now().format(format);
        return texte.substring(0, 1).toUpperCase(Locale.FRENCH) + texte.substring(1);
    }

    /**
     * "صباحاً" ou "مساءً" (en français : "Matin" ou "Soir") selon l'heure.
     */
    public static String getAmPmLabel(LocalTime time) {
        boolean matin = time.getHour() < 12;
        if (I18n.isFrench()) {
            return matin ? "Matin" : "Soir";
        }
        return matin ? "صباحاً" : "مساءً";
    }
}
