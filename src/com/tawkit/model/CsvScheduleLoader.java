package com.tawkit.model;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

/**
 * Chargeur du calendrier annuel des 366 jours à partir d'un fichier CSV.
 * Géré par le Membre 1.
 */
public class CsvScheduleLoader {

    private static final String DEFAULT_HORAIRES_DIR = "resources/horaires";
    private final Map<MonthDay, DailyPrayerTimes> scheduleCache = new HashMap<>();
    private File currentCsvFile;

    public CsvScheduleLoader() {
        this(new File(DEFAULT_HORAIRES_DIR, "horaires_ville.csv"));
    }

    public CsvScheduleLoader(File csvFile) {
        loadFromFile(csvFile);
    }

    /**
     * Charge et parse le fichier CSV d'horaires.
     * Format attendu: Mois;Jour;Fajr;Chourouq;Dohr;Asr;Maghrib;Icha
     */
    public synchronized boolean loadFromFile(File csvFile) {
        this.currentCsvFile = csvFile;
        scheduleCache.clear();

        if (csvFile == null || !csvFile.exists()) {
            System.err.println("[CsvScheduleLoader] Fichier introuvable : " + (csvFile != null ? csvFile.getPath() : "null"));
            populateFallbackData();
            return false;
        }

        int loadedCount = 0;
        try (FileInputStream fis = new FileInputStream(csvFile);
             InputStreamReader isr = new InputStreamReader(fis, StandardCharsets.UTF_8);
             BufferedReader reader = new BufferedReader(isr)) {

            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || lineNumber == 1 && line.toLowerCase().contains("mois")) {
                    // Ignorer les commentaires et la ligne d'en-tête
                    continue;
                }

                String[] parts = line.split("[;,\\t]");
                if (parts.length >= 8) {
                    try {
                        int month = Integer.parseInt(parts[0].trim());
                        int day = Integer.parseInt(parts[1].trim());

                        LocalTime fajr = parseTime(parts[2]);
                        LocalTime chourouq = parseTime(parts[3]);
                        LocalTime dohr = parseTime(parts[4]);
                        LocalTime asr = parseTime(parts[5]);
                        LocalTime maghrib = parseTime(parts[6]);
                        LocalTime icha = parseTime(parts[7]);

                        MonthDay md = MonthDay.of(month, day);
                        scheduleCache.put(md, new DailyPrayerTimes(fajr, chourouq, dohr, asr, maghrib, icha));
                        loadedCount++;
                    } catch (NumberFormatException | DateTimeParseException ex) {
                        System.err.println("[CsvScheduleLoader] Ligne ignorée (format invalide) L" + lineNumber + " : " + line);
                    }
                }
            }
            System.out.println("[CsvScheduleLoader] " + loadedCount + " jours chargés depuis " + csvFile.getName());
            return true;
        } catch (IOException e) {
            System.err.println("[CsvScheduleLoader] Erreur de lecture : " + e.getMessage());
            populateFallbackData();
            return false;
        }
    }

    private LocalTime parseTime(String val) {
        String trimmed = val.trim();
        // Supporte H:mm ou HH:mm ou HH:mm:ss
        if (trimmed.length() == 4 && trimmed.charAt(1) == ':') {
            trimmed = "0" + trimmed;
        }
        if (trimmed.length() == 5) {
            return LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("HH:mm"));
        } else if (trimmed.length() == 8) {
            return LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("HH:mm:ss"));
        }
        return LocalTime.parse(trimmed);
    }

    /**
     * Retourne les horaires correspondant à la date d'aujourd'hui (LocalDate.now()).
     */
    public DailyPrayerTimes getTodaySchedule() {
        return getScheduleForDate(LocalDate.now());
    }

    /**
     * Retourne les horaires correspondant à une date donnée.
     */
    public DailyPrayerTimes getScheduleForDate(LocalDate date) {
        if (date == null) date = LocalDate.now();
        MonthDay md = MonthDay.from(date);
        DailyPrayerTimes times = scheduleCache.get(md);
        if (times == null) {
            // Si le 29 février manque en année bissextile, repli sur le 28 février
            if (date.getMonthValue() == 2 && date.getDayOfMonth() == 29) {
                times = scheduleCache.get(MonthDay.of(2, 28));
            }
            if (times == null && !scheduleCache.isEmpty()) {
                // Repli sur le premier disponible
                times = scheduleCache.values().iterator().next();
            }
            if (times == null) {
                times = createFallbackTimes();
            }
        }
        return times;
    }

    private void populateFallbackData() {
        scheduleCache.put(MonthDay.from(LocalDate.now()), createFallbackTimes());
    }

    private DailyPrayerTimes createFallbackTimes() {
        return new DailyPrayerTimes(
                LocalTime.of(6, 30),
                LocalTime.of(8, 15),
                LocalTime.of(12, 45),
                LocalTime.of(15, 0),
                LocalTime.of(17, 15),
                LocalTime.of(19, 0)
        );
    }

    public File getCurrentCsvFile() {
        return currentCsvFile;
    }

    public int getLoadedDaysCount() {
        return scheduleCache.size();
    }
}
