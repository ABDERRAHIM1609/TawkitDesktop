package com.tawkit.model;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.HashMap;
import java.util.Map;

/**
 * Lit le fichier CSV qui contient les horaires de prière des 366 jours de l'année.
 *
 * Format d'une ligne :  Mois;Jour;Fajr;Chourouq;Dohr;Asr;Maghrib;Icha
 * Exemple :             1;1;06:14;07:34;12:50;15:31;17:41;19:11
 */
public class CsvScheduleLoader {

    // Les horaires de chaque jour de l'année, rangés par date (mois + jour)
    private final Map<MonthDay, DailyPrayerTimes> horaires = new HashMap<>();

    public CsvScheduleLoader(File csvFile) {
        loadFromFile(csvFile);
    }

    /**
     * Lit le fichier CSV ligne par ligne et remplit la table "horaires".
     */
    public void loadFromFile(File csvFile) {
        horaires.clear();

        if (!csvFile.exists()) {
            System.err.println("[CsvScheduleLoader] Fichier introuvable : " + csvFile.getPath());
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(csvFile, StandardCharsets.UTF_8))) {
            String ligne;
            int numeroLigne = 0;
            while ((ligne = reader.readLine()) != null) {
                numeroLigne++;
                ligne = ligne.trim();

                boolean ligneVide = ligne.isEmpty() || ligne.startsWith("#");
                boolean entete = (numeroLigne == 1 && ligne.toLowerCase().contains("mois"));
                if (ligneVide || entete) {
                    continue; // on ignore les commentaires et la ligne de titres
                }

                lireLigne(ligne, numeroLigne);
            }
        } catch (IOException e) {
            System.err.println("[CsvScheduleLoader] Erreur de lecture : " + e.getMessage());
        }
    }

    /**
     * Transforme UNE ligne du CSV en horaires et les range dans la table.
     */
    private void lireLigne(String ligne, int numeroLigne) {
        String[] parts = ligne.split("[;,\\t]"); // séparateur : point-virgule, virgule ou tabulation
        if (parts.length < 8) {
            return;
        }

        try {
            int mois = Integer.parseInt(parts[0].trim());
            int jour = Integer.parseInt(parts[1].trim());

            DailyPrayerTimes jourPrieres = new DailyPrayerTimes(
                    lireHeure(parts[2]), lireHeure(parts[3]), lireHeure(parts[4]),
                    lireHeure(parts[5]), lireHeure(parts[6]), lireHeure(parts[7]));

            horaires.put(MonthDay.of(mois, jour), jourPrieres);
        } catch (NumberFormatException | DateTimeException e) {
            System.err.println("[CsvScheduleLoader] Ligne ignorée (format invalide) L" + numeroLigne + " : " + ligne);
        }
    }

    /**
     * Transforme un texte comme "6:13" ou "06:13" en heure.
     */
    private LocalTime lireHeure(String texte) {
        texte = texte.trim();
        if (texte.length() == 4) {
            texte = "0" + texte; // "6:13" devient "06:13"
        }
        return LocalTime.parse(texte);
    }

    public DailyPrayerTimes getTodaySchedule() {
        return getScheduleForDate(LocalDate.now());
    }

    /**
     * Retourne les horaires d'une date. Si la date n'est pas dans le fichier,
     * on utilise le 28 février pour le 29 février, sinon des horaires par défaut.
     */
    public DailyPrayerTimes getScheduleForDate(LocalDate date) {
        DailyPrayerTimes resultat = horaires.get(MonthDay.from(date));

        if (resultat == null && date.getMonthValue() == 2 && date.getDayOfMonth() == 29) {
            resultat = horaires.get(MonthDay.of(2, 28));
        }
        if (resultat == null) {
            resultat = new DailyPrayerTimes(LocalTime.of(6, 30), LocalTime.of(8, 15), LocalTime.of(12, 45),
                    LocalTime.of(15, 0), LocalTime.of(17, 15), LocalTime.of(19, 0));
        }
        return resultat;
    }

    /**
     * Nombre de jours chargés depuis le fichier (366 pour un fichier complet).
     */
    public int getLoadedDaysCount() {
        return horaires.size();
    }
}
