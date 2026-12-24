package com.tawkit.model;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Gère les paramètres de l'application (nom de la mosquée, ville, minuteurs d'Iqama...).
 *
 * Les paramètres sont enregistrés dans un fichier texte (config/tawkit_config.properties).
 * Chaque ligne du fichier a la forme :  clé=valeur
 * Exemple :  mosque.name=Mosquée Hassan II
 */
public class ConfigManager {

    // Les "clés" : les noms des paramètres dans le fichier
    private static final String KEY_APP_LANGUAGE = "app.language";
    private static final String KEY_MOSQUE_NAME = "mosque.name";
    private static final String KEY_CITY_CSV = "city.csv";
    private static final String KEY_VOICE_ENABLED = "voice.enabled";
    private static final String KEY_VOICE_THRESHOLD = "voice.threshold";
    private static final String KEY_VOICE_GUARD_SECONDS = "voice.guard.seconds";
    private static final String KEY_VOICE_PAUSE_MS = "voice.pause.ms";
    private static final String KEY_VOICE_DEVICE = "voice.device";
    private static final String KEY_HIJRI_ADJUSTMENT = "hijri.adjustment";
    private static final String KEY_ANNOUNCEMENT_TEXT = "announcement.text";
    private static final String KEY_QURAN_VERSE = "quran.verse";
    private static final String KEY_WEATHER_TEMP = "weather.temp";
    private static final String KEY_WEATHER_MINMAX = "weather.minmax";
    private static final String KEY_DUHA_OFFSET = "duha.offset";
    private static final String KEY_PRAYER_DURATION_MINUTES = "prayer.duration.minutes";
    private static final String KEY_CLOCK_24H = "clock.format24";
    // Pour l'Iqama il y a une clé par prière : "iqama.fajr", "iqama.dohr", "iqama.asr"...
    private static final String PREFIXE_IQAMA = "iqama.";
    // Décalage manuel en minutes par horaire : "prayer.offset.fajr", "prayer.offset.chourouq", etc.
    private static final String PREFIXE_OFFSET_PRIERE = "prayer.offset.";

    // La valeur par défaut de chaque paramètre : { clé, valeur }
    private static final String[][] VALEURS_PAR_DEFAUT = {
        { KEY_APP_LANGUAGE, I18n.LANG_AR },
        { KEY_MOSQUE_NAME, "مسجد الحسن الثاني - الدار البيضاء" },
        { KEY_CITY_CSV, "horaires_casablanca.csv" },
        { PREFIXE_IQAMA + "fajr", "10" },
        { PREFIXE_IQAMA + "dohr", "10" },
        { PREFIXE_IQAMA + "asr", "10" },
        { PREFIXE_IQAMA + "maghrib", "10" },
        { PREFIXE_IQAMA + "icha", "10" },
        { KEY_PRAYER_DURATION_MINUTES, "5" },
        { PREFIXE_OFFSET_PRIERE + "fajr", "0" },
        { PREFIXE_OFFSET_PRIERE + "chourouq", "0" },
        { PREFIXE_OFFSET_PRIERE + "dohr", "0" },
        { PREFIXE_OFFSET_PRIERE + "asr", "0" },
        { PREFIXE_OFFSET_PRIERE + "maghrib", "0" },
        { PREFIXE_OFFSET_PRIERE + "icha", "0" },
        { KEY_VOICE_ENABLED, "true" },
        { KEY_VOICE_THRESHOLD, "2500" },
        { KEY_VOICE_GUARD_SECONDS, "10" },
        { KEY_VOICE_PAUSE_MS, "2500" },
        { KEY_VOICE_DEVICE, "" },
        { KEY_HIJRI_ADJUSTMENT, "0" },
        { KEY_ANNOUNCEMENT_TEXT, "قراءة الحزب الراتب جماعة بعد صلاتي الصبح والمغرب (سنة مساجد المملكة المغربية) | قال ﷺ : الصلاة عماد الدين من أقامها فقد أقام الدين | قال ﷺ : أرحنا بها يا بلال | تقبل الله صلاتكم وطاعاتكم" },
        { KEY_QURAN_VERSE, "﴿ وَمَن يُؤْمِن بِٱللَّهِ يَهْدِ قَلْبَهُۥ ﴾" },
        { KEY_WEATHER_TEMP, "21°" },
        { KEY_WEATHER_MINMAX, "24° 17°" },
        { KEY_DUHA_OFFSET, "15" },
        { KEY_CLOCK_24H, "true" },
    };

    private final File fichier;
    private final Properties proprietes = new Properties(); // la liste des paramètres en mémoire (clé -> valeur)

    public ConfigManager(File fichier) {
        this.fichier = fichier;
        load();
    }

    /**
     * Charge les paramètres : d'abord les valeurs par défaut, puis celles du fichier par-dessus.
     * Si le fichier n'existe pas encore, on le crée.
     */
    public void load() {
        initDefaults();

        if (!fichier.exists()) {
            save();
            return;
        }

        try (Reader lecteur = new FileReader(fichier, StandardCharsets.UTF_8)) {
            proprietes.load(lecteur);
        } catch (IOException e) {
            System.err.println("[ConfigManager] Erreur de lecture des paramètres : " + e.getMessage());
        }
        I18n.setLanguage(getAppLanguage());
    }

    /**
     * Remet tous les paramètres à leur valeur par défaut (en mémoire seulement : voir save()).
     */
    public void initDefaults() {
        for (String[] parametre : VALEURS_PAR_DEFAUT) {
            proprietes.setProperty(parametre[0], parametre[1]);
        }
        I18n.setLanguage(I18n.LANG_AR);
    }

    /**
     * Écrit les paramètres dans le fichier.
     */
    public void save() {
        File dossier = fichier.getParentFile();
        if (dossier != null) {
            dossier.mkdirs(); // crée le dossier "config" s'il n'existe pas
        }

        try (Writer ecrivain = new FileWriter(fichier, StandardCharsets.UTF_8)) {
            proprietes.store(ecrivain, "Parametres de Tawkit Desktop");
        } catch (IOException e) {
            System.err.println("[ConfigManager] Erreur d'enregistrement des paramètres : " + e.getMessage());
        }
    }

    // ================= Langue =================

    public String getAppLanguage() {
        return proprietes.getProperty(KEY_APP_LANGUAGE);
    }

    public void setAppLanguage(String lang) {
        proprietes.setProperty(KEY_APP_LANGUAGE, lang);
        I18n.setLanguage(lang);
    }

    // ================= Mosquée, ville et textes =================

    public String getMosqueName() {
        return proprietes.getProperty(KEY_MOSQUE_NAME);
    }

    public void setMosqueName(String name) {
        proprietes.setProperty(KEY_MOSQUE_NAME, name);
    }

    public String getCityCsv() {
        return proprietes.getProperty(KEY_CITY_CSV);
    }

    public void setCityCsv(String csv) {
        proprietes.setProperty(KEY_CITY_CSV, csv);
    }

    public String getAnnouncementText() {
        return proprietes.getProperty(KEY_ANNOUNCEMENT_TEXT);
    }

    public void setAnnouncementText(String text) {
        proprietes.setProperty(KEY_ANNOUNCEMENT_TEXT, text);
    }

    public String getQuranVerse() {
        return proprietes.getProperty(KEY_QURAN_VERSE);
    }

    public void setQuranVerse(String verse) {
        proprietes.setProperty(KEY_QURAN_VERSE, verse);
    }

    public String getWeatherTemp() {
        return proprietes.getProperty(KEY_WEATHER_TEMP);
    }

    public void setWeatherTemp(String temp) {
        proprietes.setProperty(KEY_WEATHER_TEMP, temp);
    }

    public String getWeatherMinMax() {
        return proprietes.getProperty(KEY_WEATHER_MINMAX);
    }

    public void setWeatherMinMax(String minmax) {
        proprietes.setProperty(KEY_WEATHER_MINMAX, minmax);
    }

    // ================= Iqama (une durée en minutes par prière) =================

    /**
     * Durée d'attente de l'Iqama pour une prière (ex : "Dohr" ou "dohr").
     * Si la prière est inconnue, on retourne 10 minutes.
     */
    public int getIqamaMinutes(String prayerName) {
        if (prayerName == null) {
            return 10;
        }
        return lireEntier(PREFIXE_IQAMA + prayerName.toLowerCase(), 10);
    }

    public void setIqamaMinutes(String prayerName, int minutes) {
        proprietes.setProperty(PREFIXE_IQAMA + prayerName.toLowerCase(), String.valueOf(minutes));
    }

    /**
     * Durée de la prière après l'Iqama pendant laquelle l'écran reste 100 % noir (5 minutes par défaut).
     */
    public int getPrayerDurationMinutes() {
        return Math.max(1, Math.min(60, lireEntier(KEY_PRAYER_DURATION_MINUTES, 5)));
    }

    public void setPrayerDurationMinutes(int minutes) {
        int borne = Math.max(1, Math.min(60, minutes));
        proprietes.setProperty(KEY_PRAYER_DURATION_MINUTES, String.valueOf(borne));
    }

    // ================= Ajustement manuel des horaires de prière (en minutes) =================

    public int getPrayerOffsetMinutes(String prayerName) {
        if (prayerName == null) {
            return 0;
        }
        return lireEntier(PREFIXE_OFFSET_PRIERE + prayerName.toLowerCase(), 0);
    }

    public void setPrayerOffsetMinutes(String prayerName, int offsetMinutes) {
        if (prayerName != null) {
            proprietes.setProperty(PREFIXE_OFFSET_PRIERE + prayerName.toLowerCase(), String.valueOf(offsetMinutes));
        }
    }

    /**
     * Applique les décalages manuels configurés aux 6 horaires d'une journée.
     */
    public DailyPrayerTimes applyPrayerOffsets(DailyPrayerTimes horairesBruts) {
        if (horairesBruts == null) {
            return null;
        }
        return horairesBruts.withOffsets(
                getPrayerOffsetMinutes(DailyPrayerTimes.FAJR),
                getPrayerOffsetMinutes(DailyPrayerTimes.CHOUROUQ),
                getPrayerOffsetMinutes(DailyPrayerTimes.DOHR),
                getPrayerOffsetMinutes(DailyPrayerTimes.ASR),
                getPrayerOffsetMinutes(DailyPrayerTimes.MAGHRIB),
                getPrayerOffsetMinutes(DailyPrayerTimes.ICHA)
        );
    }

    // ================= Microphone =================

    public boolean isVoiceEnabled() {
        return Boolean.parseBoolean(proprietes.getProperty(KEY_VOICE_ENABLED));
    }

    public void setVoiceEnabled(boolean enabled) {
        proprietes.setProperty(KEY_VOICE_ENABLED, String.valueOf(enabled));
    }

    public int getVoiceThreshold() {
        return lireEntier(KEY_VOICE_THRESHOLD, 2500);
    }

    public void setVoiceThreshold(int threshold) {
        proprietes.setProperty(KEY_VOICE_THRESHOLD, String.valueOf(threshold));
    }

    public int getVoiceGuardSeconds() {
        return Math.max(0, lireEntier(KEY_VOICE_GUARD_SECONDS, 10));
    }

    public void setVoiceGuardSeconds(int seconds) {
        proprietes.setProperty(KEY_VOICE_GUARD_SECONDS, String.valueOf(Math.max(0, seconds)));
    }

    public int getVoicePauseMs() {
        return Math.max(0, Math.min(15000, lireEntier(KEY_VOICE_PAUSE_MS, 2500)));
    }

    public void setVoicePauseMs(int millis) {
        int borne = Math.max(0, Math.min(15000, millis));
        proprietes.setProperty(KEY_VOICE_PAUSE_MS, String.valueOf(borne));
    }

    public String getVoiceDevice() {
        return proprietes.getProperty(KEY_VOICE_DEVICE, "").trim();
    }

    public void setVoiceDevice(String deviceName) {
        proprietes.setProperty(KEY_VOICE_DEVICE, (deviceName != null) ? deviceName.trim() : "");
    }

    // ================= Calendrier et horloge =================

    public int getHijriAdjustment() {
        return lireEntier(KEY_HIJRI_ADJUSTMENT, 0);
    }

    public void setHijriAdjustment(int adjustment) {
        proprietes.setProperty(KEY_HIJRI_ADJUSTMENT, String.valueOf(adjustment));
    }

    public int getDuhaOffset() {
        return lireEntier(KEY_DUHA_OFFSET, 15);
    }

    public void setDuhaOffset(int minutes) {
        proprietes.setProperty(KEY_DUHA_OFFSET, String.valueOf(minutes));
    }

    public boolean isClock24h() {
        return Boolean.parseBoolean(proprietes.getProperty(KEY_CLOCK_24H));
    }

    public void setClock24h(boolean is24) {
        proprietes.setProperty(KEY_CLOCK_24H, String.valueOf(is24));
    }

    /**
     * Lit un paramètre qui est un nombre entier.
     * Si le paramètre est absent ou n'est pas un nombre, on retourne "parDefaut".
     */
    private int lireEntier(String cle, int parDefaut) {
        try {
            return Integer.parseInt(proprietes.getProperty(cle, "").trim());
        } catch (NumberFormatException e) {
            return parDefaut;
        }
    }
}
