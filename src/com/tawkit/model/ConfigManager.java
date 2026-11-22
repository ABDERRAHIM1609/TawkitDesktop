package com.tawkit.model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Gère la configuration externe de l'application via tawkit_config.properties.
 * Géré par le Membre 1.
 */
public class ConfigManager {

    private static final String DEFAULT_CONFIG_PATH = "config/tawkit_config.properties";

    public static final String KEY_MOSQUE_NAME = "mosque.name";
    public static final String KEY_CITY_CSV = "city.csv";
    public static final String KEY_IQAMA_FAJR = "iqama.fajr";
    public static final String KEY_IQAMA_DOHR = "iqama.dohr";
    public static final String KEY_IQAMA_ASR = "iqama.asr";
    public static final String KEY_IQAMA_MAGHRIB = "iqama.maghrib";
    public static final String KEY_IQAMA_ICHA = "iqama.icha";
    public static final String KEY_VOICE_ENABLED = "voice.enabled";
    public static final String KEY_VOICE_THRESHOLD = "voice.threshold";
    public static final String KEY_HIJRI_ADJUSTMENT = "hijri.adjustment";
    public static final String KEY_ANNOUNCEMENT_TEXT = "announcement.text";

    private final File configFile;
    private final Properties properties = new Properties();

    public ConfigManager() {
        this(new File(DEFAULT_CONFIG_PATH));
    }

    public ConfigManager(File configFile) {
        this.configFile = configFile;
        load();
    }

    /**
     * Charge le fichier properties ou l'initialise avec les valeurs par défaut s'il n'existe pas.
     */
    public synchronized void load() {
        if (!configFile.exists()) {
            initDefaults();
            save();
            return;
        }

        try (FileInputStream fis = new FileInputStream(configFile);
             InputStreamReader reader = new InputStreamReader(fis, StandardCharsets.UTF_8)) {
            properties.load(reader);
            ensureDefaults();
        } catch (IOException e) {
            System.err.println("[ConfigManager] Erreur lors du chargement : " + e.getMessage());
            initDefaults();
        }
    }

    private void initDefaults() {
        properties.setProperty(KEY_MOSQUE_NAME, "Grande Mosquée Al-Rahma");
        properties.setProperty(KEY_CITY_CSV, "horaires_ville.csv");
        properties.setProperty(KEY_IQAMA_FAJR, "20");
        properties.setProperty(KEY_IQAMA_DOHR, "15");
        properties.setProperty(KEY_IQAMA_ASR, "15");
        properties.setProperty(KEY_IQAMA_MAGHRIB, "10");
        properties.setProperty(KEY_IQAMA_ICHA, "15");
        properties.setProperty(KEY_VOICE_ENABLED, "true");
        properties.setProperty(KEY_VOICE_THRESHOLD, "2500");
        properties.setProperty(KEY_HIJRI_ADJUSTMENT, "0");
        properties.setProperty(KEY_ANNOUNCEMENT_TEXT,
                "Prière du Vendredi à 13h15 | Prière de bien éteindre vos téléphones portables | Qu'Allah accepte vos prières");
    }

    private void ensureDefaults() {
        if (!properties.containsKey(KEY_MOSQUE_NAME)) properties.setProperty(KEY_MOSQUE_NAME, "Grande Mosquée Al-Rahma");
        if (!properties.containsKey(KEY_CITY_CSV)) properties.setProperty(KEY_CITY_CSV, "horaires_ville.csv");
        if (!properties.containsKey(KEY_IQAMA_FAJR)) properties.setProperty(KEY_IQAMA_FAJR, "20");
        if (!properties.containsKey(KEY_IQAMA_DOHR)) properties.setProperty(KEY_IQAMA_DOHR, "15");
        if (!properties.containsKey(KEY_IQAMA_ASR)) properties.setProperty(KEY_IQAMA_ASR, "15");
        if (!properties.containsKey(KEY_IQAMA_MAGHRIB)) properties.setProperty(KEY_IQAMA_MAGHRIB, "10");
        if (!properties.containsKey(KEY_IQAMA_ICHA)) properties.setProperty(KEY_IQAMA_ICHA, "15");
        if (!properties.containsKey(KEY_VOICE_ENABLED)) properties.setProperty(KEY_VOICE_ENABLED, "true");
        if (!properties.containsKey(KEY_VOICE_THRESHOLD)) properties.setProperty(KEY_VOICE_THRESHOLD, "2500");
        if (!properties.containsKey(KEY_HIJRI_ADJUSTMENT)) properties.setProperty(KEY_HIJRI_ADJUSTMENT, "0");
        if (!properties.containsKey(KEY_ANNOUNCEMENT_TEXT)) {
            properties.setProperty(KEY_ANNOUNCEMENT_TEXT,
                    "Prière du Vendredi à 13h15 | Prière de bien éteindre vos téléphones portables | Qu'Allah accepte vos prières");
        }
    }

    /**
     * Sauvegarde les propriétés dans config/tawkit_config.properties en UTF-8.
     */
    public synchronized void save() {
        File parent = configFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (FileOutputStream fos = new FileOutputStream(configFile);
             OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
            properties.store(writer, "Configuration Tawkit Desktop (Généré automatiquement)");
            System.out.println("[ConfigManager] Configuration enregistrée dans " + configFile.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("[ConfigManager] Erreur lors de la sauvegarde : " + e.getMessage());
        }
    }

    // Getters et Setters typés
    public String getMosqueName() {
        return properties.getProperty(KEY_MOSQUE_NAME, "Mosquée");
    }

    public void setMosqueName(String name) {
        properties.setProperty(KEY_MOSQUE_NAME, name);
    }

    public String getCityCsv() {
        return properties.getProperty(KEY_CITY_CSV, "horaires_ville.csv");
    }

    public void setCityCsv(String csv) {
        properties.setProperty(KEY_CITY_CSV, csv);
    }

    public int getIqamaMinutes(String prayerName) {
        if (prayerName == null) return 15;
        String key = switch (prayerName.trim().toLowerCase()) {
            case "fajr" -> KEY_IQAMA_FAJR;
            case "dohr", "dhuhr", "zuhr" -> KEY_IQAMA_DOHR;
            case "asr" -> KEY_IQAMA_ASR;
            case "maghrib", "maghreb" -> KEY_IQAMA_MAGHRIB;
            case "icha", "isha" -> KEY_IQAMA_ICHA;
            default -> null;
        };
        if (key != null) {
            return getInt(key, 15);
        }
        return 15;
    }

    public int getIqamaFajr() { return getInt(KEY_IQAMA_FAJR, 20); }
    public void setIqamaFajr(int val) { properties.setProperty(KEY_IQAMA_FAJR, String.valueOf(val)); }

    public int getIqamaDohr() { return getInt(KEY_IQAMA_DOHR, 15); }
    public void setIqamaDohr(int val) { properties.setProperty(KEY_IQAMA_DOHR, String.valueOf(val)); }

    public int getIqamaAsr() { return getInt(KEY_IQAMA_ASR, 15); }
    public void setIqamaAsr(int val) { properties.setProperty(KEY_IQAMA_ASR, String.valueOf(val)); }

    public int getIqamaMaghrib() { return getInt(KEY_IQAMA_MAGHRIB, 10); }
    public void setIqamaMaghrib(int val) { properties.setProperty(KEY_IQAMA_MAGHRIB, String.valueOf(val)); }

    public int getIqamaIcha() { return getInt(KEY_IQAMA_ICHA, 15); }
    public void setIqamaIcha(int val) { properties.setProperty(KEY_IQAMA_ICHA, String.valueOf(val)); }

    public boolean isVoiceEnabled() {
        return Boolean.parseBoolean(properties.getProperty(KEY_VOICE_ENABLED, "true"));
    }

    public void setVoiceEnabled(boolean enabled) {
        properties.setProperty(KEY_VOICE_ENABLED, String.valueOf(enabled));
    }

    public int getVoiceThreshold() {
        return getInt(KEY_VOICE_THRESHOLD, 2500);
    }

    public void setVoiceThreshold(int threshold) {
        properties.setProperty(KEY_VOICE_THRESHOLD, String.valueOf(threshold));
    }

    public int getHijriAdjustment() {
        return getInt(KEY_HIJRI_ADJUSTMENT, 0);
    }

    public void setHijriAdjustment(int adjustment) {
        properties.setProperty(KEY_HIJRI_ADJUSTMENT, String.valueOf(adjustment));
    }

    public String getAnnouncementText() {
        return properties.getProperty(KEY_ANNOUNCEMENT_TEXT, "");
    }

    public void setAnnouncementText(String text) {
        properties.setProperty(KEY_ANNOUNCEMENT_TEXT, text != null ? text : "");
    }

    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(properties.getProperty(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public Properties getRawProperties() {
        return properties;
    }
}
