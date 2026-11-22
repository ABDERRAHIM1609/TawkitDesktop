package com.tawkit.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Représente les horaires de prière d'une journée avec support bilingue et calcul du Duha.
 * Géré par le Membre 1.
 */
public class DailyPrayerTimes {

    public static final String FAJR = "Fajr";
    public static final String CHOUROUQ = "Chourouq";
    public static final String DOHR = "Dohr";
    public static final String ASR = "Asr";
    public static final String MAGHRIB = "Maghrib";
    public static final String ICHA = "Icha";

    public static final List<String> ALL_NAMES = Collections.unmodifiableList(
            Arrays.asList(FAJR, CHOUROUQ, DOHR, ASR, MAGHRIB, ICHA)
    );

    public static final List<String> MANDATORY_NAMES = Collections.unmodifiableList(
            Arrays.asList(FAJR, DOHR, ASR, MAGHRIB, ICHA)
    );

    // Ordre des 5 prières pour l'affichage des arches (de droite à gauche : Fajr -> Dohr -> Asr -> Maghrib -> Icha)
    public static final List<String> FIVE_PRAYERS_RTL = Collections.unmodifiableList(
            Arrays.asList(ICHA, MAGHRIB, ASR, DOHR, FAJR)
    );

    private final LocalTime fajr;
    private final LocalTime chourouq;
    private final LocalTime dohr;
    private final LocalTime asr;
    private final LocalTime maghrib;
    private final LocalTime icha;

    public DailyPrayerTimes(LocalTime fajr, LocalTime chourouq, LocalTime dohr,
                            LocalTime asr, LocalTime maghrib, LocalTime icha) {
        this.fajr = Objects.requireNonNull(fajr, "Fajr ne peut pas être null");
        this.chourouq = Objects.requireNonNull(chourouq, "Chourouq ne peut pas être null");
        this.dohr = Objects.requireNonNull(dohr, "Dohr ne peut pas être null");
        this.asr = Objects.requireNonNull(asr, "Asr ne peut pas être null");
        this.maghrib = Objects.requireNonNull(maghrib, "Maghrib ne peut pas être null");
        this.icha = Objects.requireNonNull(icha, "Icha ne peut pas être null");
    }

    public LocalTime getFajr() {
        return fajr;
    }

    public LocalTime getChourouq() {
        return chourouq;
    }

    /**
     * L'heure du Duha commence traditionnellement après le lever du soleil (Chourouq).
     */
    public LocalTime getDuha(int offsetMinutes) {
        return chourouq.plusMinutes(Math.max(5, offsetMinutes));
    }

    public LocalTime getDuha() {
        return getDuha(15);
    }

    public LocalTime getDohr() {
        return dohr;
    }

    public LocalTime getAsr() {
        return asr;
    }

    public LocalTime getMaghrib() {
        return maghrib;
    }

    public LocalTime getIcha() {
        return icha;
    }

    /**
     * Retourne l'heure correspondant au nom de la prière (insensible à la casse).
     */
    public LocalTime getTime(String prayerName) {
        if (prayerName == null) return null;
        String normalized = prayerName.trim().toLowerCase();
        return switch (normalized) {
            case "fajr" -> fajr;
            case "chourouq", "shurouq", "sunrise" -> chourouq;
            case "duha", "doha" -> getDuha();
            case "dohr", "dhuhr", "zuhr" -> dohr;
            case "asr" -> asr;
            case "maghrib", "maghreb" -> maghrib;
            case "icha", "isha" -> icha;
            default -> null;
        };
    }

    public static String getArabicName(String prayerName) {
        if (prayerName == null) return "";
        String normalized = prayerName.trim().toLowerCase();
        return switch (normalized) {
            case "fajr" -> "الفجر";
            case "chourouq", "shurouq", "sunrise" -> "الشروق";
            case "duha", "doha" -> "الضحى";
            case "dohr", "dhuhr", "zuhr" -> "الظهر";
            case "asr" -> "العصر";
            case "maghrib", "maghreb" -> "المغرب";
            case "icha", "isha" -> "العشاء";
            default -> prayerName;
        };
    }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
        return String.format("DailyPrayerTimes[Fajr=%s, Chourouq=%s, Dohr=%s, Asr=%s, Maghrib=%s, Icha=%s]",
                fajr.format(fmt), chourouq.format(fmt), dohr.format(fmt),
                asr.format(fmt), maghrib.format(fmt), icha.format(fmt));
    }
}
