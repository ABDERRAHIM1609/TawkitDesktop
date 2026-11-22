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
    public static final String KEY_QURAN_VERSE = "quran.verse";
    public static final String KEY_WEATHER_TEMP = "weather.temp";
    public static final String KEY_WEATHER_MINMAX = "weather.minmax";

    private final File configFile;
    private final Properties properties = new Properties();

    public ConfigManager() {
        this(new File(DEFAULT_CONFIG_PATH));
    }

    public ConfigManager(File configFile) {
        this.configFile = configFile;
        load();
    }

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
        properties.setProperty(KEY_MOSQUE_NAME, "مسجد النور");
        properties.setProperty(KEY_CITY_CSV, "horaires_ville.csv");
        properties.setProperty(KEY_IQAMA_FAJR, "10");
        properties.setProperty(KEY_IQAMA_DOHR, "10");
        properties.setProperty(KEY_IQAMA_ASR, "10");
        properties.setProperty(KEY_IQAMA_MAGHRIB, "10");
        properties.setProperty(KEY_IQAMA_ICHA, "10");
        properties.setProperty(KEY_VOICE_ENABLED, "true");
        properties.setProperty(KEY_VOICE_THRESHOLD, "2500");
        properties.setProperty(KEY_HIJRI_ADJUSTMENT, "0");
        properties.setProperty(KEY_ANNOUNCEMENT_TEXT,
                "قال ﷺ : ما ملأ ابن آدم وعاءً شرًا من بطنه | قال ﷺ : الصلاة عماد الدين | قال ﷺ : أرحنا بها يا بلال");
        properties.setProperty(KEY_QURAN_VERSE, "﴿ وَمَن يُؤْمِن بِٱللَّهِ يَهْدِ قَلْبَهُۥ ﴾");
        properties.setProperty(KEY_WEATHER_TEMP, "22°");
        properties.setProperty(KEY_WEATHER_MINMAX, "30° 22°");
    }

    private void ensureDefaults() {
        if (!properties.containsKey(KEY_MOSQUE_NAME)) properties.setProperty(KEY_MOSQUE_NAME, "مسجد النور");
        if (!properties.containsKey(KEY_CITY_CSV)) properties.setProperty(KEY_CITY_CSV, "horaires_ville.csv");
        if (!properties.containsKey(KEY_IQAMA_FAJR)) properties.setProperty(KEY_IQAMA_FAJR, "10");
        if (!properties.containsKey(KEY_IQAMA_DOHR)) properties.setProperty(KEY_IQAMA_DOHR, "10");
        if (!properties.containsKey(KEY_IQAMA_ASR)) properties.setProperty(KEY_IQAMA_ASR, "10");
        if (!properties.containsKey(KEY_IQAMA_MAGHRIB)) properties.setProperty(KEY_IQAMA_MAGHRIB, "10");
        if (!properties.containsKey(KEY_IQAMA_ICHA)) properties.setProperty(KEY_IQAMA_ICHA, "10");
        if (!properties.containsKey(KEY_VOICE_ENABLED)) properties.setProperty(KEY_VOICE_ENABLED, "true");
        if (!properties.containsKey(KEY_VOICE_THRESHOLD)) properties.setProperty(KEY_VOICE_THRESHOLD, "2500");
        if (!properties.containsKey(KEY_HIJRI_ADJUSTMENT)) properties.setProperty(KEY_HIJRI_ADJUSTMENT, "0");
        if (!properties.containsKey(KEY_ANNOUNCEMENT_TEXT)) {
            properties.setProperty(KEY_ANNOUNCEMENT_TEXT,
                    "قال ﷺ : ما ملأ ابن آدم وعاءً شرًا من بطنه | قال ﷺ : الصلاة عماد الدين | قال ﷺ : أرحنا بها يا بلال");
        }
        if (!properties.containsKey(KEY_QURAN_VERSE)) {
            properties.setProperty(KEY_QURAN_VERSE, "﴿ وَمَن يُؤْمِن بِٱللَّهِ يَهْدِ قَلْبَهُۥ ﴾");
        }
        if (!properties.containsKey(KEY_WEATHER_TEMP)) properties.setProperty(KEY_WEATHER_TEMP, "22°");
        if (!properties.containsKey(KEY_WEATHER_MINMAX)) properties.setProperty(KEY_WEATHER_MINMAX, "30° 22°");
    }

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
        return properties.getProperty(KEY_MOSQUE_NAME, "مسجد النور");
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
        if (prayerName == null) return 10;
        String key = switch (prayerName.trim().toLowerCase()) {
            case "fajr" -> KEY_IQAMA_FAJR;
            case "dohr", "dhuhr", "zuhr" -> KEY_IQAMA_DOHR;
            case "asr" -> KEY_IQAMA_ASR;
            case "maghrib", "maghreb" -> KEY_IQAMA_MAGHRIB;
            case "icha", "isha" -> KEY_IQAMA_ICHA;
            default -> null;
        };
        if (key != null) {
            return getInt(key, 10);
        }
        return 10;
    }

    public int getIqamaFajr() { return getInt(KEY_IQAMA_FAJR, 10); }
    public void setIqamaFajr(int val) { properties.setProperty(KEY_IQAMA_FAJR, String.valueOf(val)); }

    public int getIqamaDohr() { return getInt(KEY_IQAMA_DOHR, 10); }
    public void setIqamaDohr(int val) { properties.setProperty(KEY_IQAMA_DOHR, String.valueOf(val)); }

    public int getIqamaAsr() { return getInt(KEY_IQAMA_ASR, 10); }
    public void setIqamaAsr(int val) { properties.setProperty(KEY_IQAMA_ASR, String.valueOf(val)); }

    public int getIqamaMaghrib() { return getInt(KEY_IQAMA_MAGHRIB, 10); }
    public void setIqamaMaghrib(int val) { properties.setProperty(KEY_IQAMA_MAGHRIB, String.valueOf(val)); }

    public int getIqamaIcha() { return getInt(KEY_IQAMA_ICHA, 10); }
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

    public String getQuranVerse() {
        return properties.getProperty(KEY_QURAN_VERSE, "﴿ وَمَن يُؤْمِن بِٱللَّهِ يَهْدِ قَلْبَهُۥ ﴾");
    }

    public void setQuranVerse(String verse) {
        properties.setProperty(KEY_QURAN_VERSE, verse != null ? verse : "");
    }

    public String getWeatherTemp() {
        return properties.getProperty(KEY_WEATHER_TEMP, "22°");
    }

    public void setWeatherTemp(String temp) {
        properties.setProperty(KEY_WEATHER_TEMP, temp);
    }

    public String getWeatherMinMax() {
        return properties.getProperty(KEY_WEATHER_MINMAX, "30° 22°");
    }

    public void setWeatherMinMax(String minmax) {
        properties.setProperty(KEY_WEATHER_MINMAX, minmax);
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
