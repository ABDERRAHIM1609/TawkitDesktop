package com.tawkit.model;

import java.time.LocalTime;

/**
 * Les horaires de prière d'UNE journée : Fajr, Chourouq (lever du soleil), Dohr, Asr, Maghrib, Icha.
 * Cette classe ne fait que stocker les 6 heures (c'est un simple "conteneur de données").
 */
public class DailyPrayerTimes {

    // Les noms des prières (utilisés partout dans le programme)
    public static final String FAJR = "Fajr";
    public static final String CHOUROUQ = "Chourouq";
    public static final String DOHR = "Dohr";
    public static final String ASR = "Asr";
    public static final String MAGHRIB = "Maghrib";
    public static final String ICHA = "Icha";

    // Les 5 prières obligatoires, dans l'ordre de la journée (Chourouq n'est pas une prière)
    public static final String[] MANDATORY_NAMES = { FAJR, DOHR, ASR, MAGHRIB, ICHA };

    // Les mêmes 5 prières, dans l'ordre d'affichage de droite à gauche (écran en arabe)
    public static final String[] FIVE_PRAYERS_RTL = { ICHA, MAGHRIB, ASR, DOHR, FAJR };

    // Tableaux "parallèles" : NOMS[i] correspond à NOMS_ARABES[i]
    private static final String[] NOMS = { FAJR, CHOUROUQ, DOHR, ASR, MAGHRIB, ICHA };
    private static final String[] NOMS_ARABES = { "الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء" };

    private final LocalTime fajr;
    private final LocalTime chourouq;
    private final LocalTime dohr;
    private final LocalTime asr;
    private final LocalTime maghrib;
    private final LocalTime icha;

    public DailyPrayerTimes(LocalTime fajr, LocalTime chourouq, LocalTime dohr,
                            LocalTime asr, LocalTime maghrib, LocalTime icha) {
        this.fajr = fajr;
        this.chourouq = chourouq;
        this.dohr = dohr;
        this.asr = asr;
        this.maghrib = maghrib;
        this.icha = icha;
    }

    public LocalTime getFajr() {
        return fajr;
    }

    public LocalTime getChourouq() {
        return chourouq;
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
     * L'heure du Duha = quelques minutes après le Chourouq (au minimum 5 minutes).
     */
    public LocalTime getDuha(int offsetMinutes) {
        return chourouq.plusMinutes(Math.max(5, offsetMinutes));
    }

    public LocalTime getDuha() {
        return getDuha(15);
    }

    /**
     * Retourne une copie des horaires du jour avec un décalage manuel (en minutes, positif ou négatif)
     * appliqué à chaque horaire.
     */
    public DailyPrayerTimes withOffsets(int fajrOffset, int chourouqOffset, int dohrOffset,
                                        int asrOffset, int maghribOffset, int ichaOffset) {
        return new DailyPrayerTimes(
                fajr.plusMinutes(fajrOffset),
                chourouq.plusMinutes(chourouqOffset),
                dohr.plusMinutes(dohrOffset),
                asr.plusMinutes(asrOffset),
                maghrib.plusMinutes(maghribOffset),
                icha.plusMinutes(ichaOffset)
        );
    }

    /**
     * Retourne l'heure d'une prière à partir de son nom (majuscules/minuscules ignorées).
     * Retourne null si le nom est inconnu.
     */
    public LocalTime getTime(String prayerName) {
        if (FAJR.equalsIgnoreCase(prayerName)) return fajr;
        if (CHOUROUQ.equalsIgnoreCase(prayerName)) return chourouq;
        if (DOHR.equalsIgnoreCase(prayerName)) return dohr;
        if (ASR.equalsIgnoreCase(prayerName)) return asr;
        if (MAGHRIB.equalsIgnoreCase(prayerName)) return maghrib;
        if (ICHA.equalsIgnoreCase(prayerName)) return icha;
        return null;
    }

    /**
     * Retourne le nom arabe d'une prière (ex : "Dohr" -> "الظهر").
     * Si le nom est inconnu, on retourne le nom tel quel.
     */
    public static String getArabicName(String prayerName) {
        if (prayerName == null) return "";
        for (int i = 0; i < NOMS.length; i++) {
            if (NOMS[i].equalsIgnoreCase(prayerName)) {
                return NOMS_ARABES[i];
            }
        }
        return prayerName;
    }

    @Override
    public String toString() {
        return "DailyPrayerTimes[Fajr=" + fajr + ", Chourouq=" + chourouq + ", Dohr=" + dohr
                + ", Asr=" + asr + ", Maghrib=" + maghrib + ", Icha=" + icha + "]";
    }
}
