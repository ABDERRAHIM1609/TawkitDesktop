package com.tawkit.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Gestionnaire du bilinguisme (Arabe / Français) pour Tawkit Desktop.
 */
public class I18n {

    public static final String LANG_AR = "ar";
    public static final String LANG_FR = "fr";

    private static String currentLang = LANG_AR;

    private static final Map<String, String> AR_MAP = new HashMap<>();
    private static final Map<String, String> FR_MAP = new HashMap<>();

    static {
        // En-tête & Onglets
        put("admin.title", "إعدادات برنامج توقيت المسجد - Tawkit Desktop", "Administration & Paramètres - Tawkit Desktop");
        put("admin.subtitle", "التحكم في الشاشات، الأذان، الإقامة والميكروفون", "Contrôle des écrans TV, de l'Adhan, de l'Iqama et du microphone");
        put("tab.mosque", "المسجد والإعلانات", "Mosquée & Annonces");
        put("tab.schedule", "المواقيت والتقويم", "Horaires & Calendrier");
        put("tab.iqama", "أوقات انتظار الإقامة", "Minuteurs d'Iqama");
        put("tab.audio", "الميكروفون والصوت", "Microphone & Audio");

        // Langue
        put("lang.label", "اللغة / Langue :", "Langue / اللغة :");
        put("lang.ar", "العربية (Arabic)", "العربية (Arabe)");
        put("lang.fr", "Français (French)", "Français (French)");

        // Onglet 1 : Mosquée & Annonces
        put("mosque.identity", "هوية المسجد والاسم الرسمي", "Identité de la Mosquée");
        put("mosque.name", "اسم المسجد :", "Nom de la mosquée :");
        put("mosque.name.tip", "الاسم الذي يظهر أعلى شاشة التلفاز", "Nom affiché en haut de l'écran TV");
        put("mosque.preview", "معاينة اسم المسجد على الشاشة :", "Aperçu du nom sur l'écran :");
        put("quran.section", "الآية القرآنية الكريمة (وسط الشاشة)", "Verset Coranique Calligraphié (Centre)");
        put("quran.verse", "الآية القرآنية الكريمة :", "Verset coranique affiché :");
        put("quran.presets", "آيات مختارة جاهزة :", "Modèles de versets prédéfinis :");
        put("quran.preview", "معاينة الآية الكريمة :", "Aperçu de la calligraphie :");
        put("announcements.section", "شريط الأحاديث والإعلانات (أسفل الشاشة)", "Bandeau d'annonces & Hadiths (Bas)");
        put("announcements", "نص الإعلانات والأحاديث (افصل بينها بـ '|') :", "Textes d'annonces & hadiths (séparateur '|') :");
        put("announcements.quick", "إضافة سريعة :", "Ajout rapide :");
        put("announcements.hizb", "+ الحزب الراتب", "+ Hizb Rateb");
        put("announcements.jumuaa", "+ صلاة الجمعة", "+ Prière Vendredi");
        put("announcements.lesson", "+ درس ديني", "+ Cours religieux");
        put("announcements.janaza", "+ صلاة جنازة", "+ Prière funéraire");
        put("announcements.donation", "+ حملة تبرع", "+ Collecte de dons");
        put("morocco.title", "المملكة المغربية", "Royaume du Maroc");
        put("morocco.habous", "وزارة الأوقاف والشؤون الإسلامية", "Ministère des Habous et des Affaires Islamiques");
        put("weather.title", "حالة الطقس ودرجات الحرارة", "Météo et Températures");
        put("weather.current", "الحالية :", "Actuelle :");
        put("weather.minmax", "الصغرى / الكبرى :", "Min / Max :");

        // Onglet 2 : Horaires & Calendrier
        put("schedule.section", "ملف مواقيت الصلاة السنوي", "Fichier CSV des Horaires Annuels");
        put("city.csv", "ملف المواقيت (CSV) :", "Fichier CSV annuel :");
        put("today.times.title", "مواقيت صلاة اليوم حسب التقويم المختار :", "Horaires du jour selon le calendrier choisi :");
        put("calendar.section", "صلاة الضحى والتقويم الهجري", "Délai Duha & Calendrier Hégirien");
        put("hijri.adj", "تعديل التاريخ الهجري (أيام) :", "Ajustement date Hégirienne (jours) :");
        put("duha.offset", "وقت صلاة الضحى بعد الشروق (دقائق) :", "Délai prière Duha après Shuruq (min) :");
        put("duha.preview", "وقت الضحى المحسوب :", "Heure du Duha calculée :");
        put("clock.format", "صيغة عرض الساعة :", "Format d'affichage de l'horloge :");
        put("clock.24h", "نظام 24 ساعة (مثال: 14:35)", "Format 24 heures (ex: 14:35)");
        put("clock.12h", "نظام 12 ساعة (مثال: 2:35)", "Format 12 heures (ex: 2:35)");

        // Onglet 3 : Iqama
        put("iqama.header", "أوقات انتظار الإقامة بالدقائق (تظهر في قمة كل محراب) :", "Temps d'attente d'Iqama en minutes (affiché au sommet des arches) :");
        put("iqama.apply.all", "تطبيق على جميع الصلوات :", "Appliquer à toutes les prières :");
        put("iqama.min", "دقيقة", "min");
        put("fajr", "الفجر :", "Fajr (الفجر) :");
        put("dohr", "الظهر :", "Dohr (الظهر) :");
        put("asr", "العصر :", "Asr (العصر) :");
        put("maghrib", "المغرب :", "Maghrib (المغرب) :");
        put("icha", "العشاء :", "Icha (العشاء) :");

        // Onglet 4 : Audio & Micro
        put("adhan.section", "مشغل الأذان الحقيقي (تكبيرتان)", "Lecteur d'Adhan Réel (Deux Takbîrs)");
        put("adhan.file.info", "ملف الصوت : adhan.wav (تسجيل حقيقي نقي 44.1 kHz - تكبيرتان)", "Fichier audio : adhan.wav (Enregistrement réel 44.1 kHz - Deux Takbîrs)");
        put("adhan.play", "▶ تشغيل صوت الأذان الحقيقي", "▶ Écouter l'Adhan réel");
        put("adhan.stop", "■ إيقاف الصوت", "■ Arrêter l'audio");
        put("voice.section", "الكشف التلقائي عن صوت الإقامة بالميكروفون", "Détection Vocale de l'Iqama au Microphone");
        put("voice.enable", "تفعيل الكشف التلقائي عن صوت الإقامة عبر الميكروفون", "Activer la détection vocale de l'Iqama au micro");
        put("voice.threshold", "حساسية الميكروفون (عتبة RMS) :", "Sensibilité du micro (Seuil RMS) :");
        put("voice.live", "مستوى صوت الميكروفون المباشر :", "Volume du microphone en direct :");
        put("btn.mic.test", "بدء اختبار الميكروفون في المسجد", "Tester le microphone en direct");
        put("btn.mic.stop", "إيقاف اختبار الميكروفون", "Arrêter le test du microphone");
        put("mic.inactive", "الميكروفون غير نشط (اضغط بدء الاختبار)", "Micro inactif (cliquez sur Tester)");
        put("mic.active", "مستوى RMS : ", "Niveau RMS : ");
        put("mic.exceeded", " [تم تجاوز العتبة! الصوت مرتفع]", " [SEUIL DÉPASSÉ ! Voix détectée]");

        // Boutons généraux
        put("btn.save", "حفظ وتطبيق التغييرات", "Enregistrer & Appliquer");
        put("btn.cancel", "إلغاء", "Annuler");
        put("btn.defaults", "استعادة الافتراضيات", "Restaurer par défaut");
        put("btn.simulate", "تجربة الأذان والإقامة الآن", "Simuler Adhan & Iqama");
        put("btn.simulate.tip", "تشغيل أذان تجريبي والانتقال لشاشة الانتظار لاختبار النظام", "Déclenche le cycle complet pour tester l'installation");

        // Messages d'alerte
        put("msg.saved.title", "تم الحفظ بنجاح", "Configuration enregistrée");
        put("msg.saved.body", "تم حفظ وتطبيق جميع الإعدادات بنجاح!", "Tous les paramètres ont été enregistrés et appliqués !");
        put("msg.reset.title", "استعادة الافتراضيات", "Réinitialisation");
        put("msg.reset.confirm", "هل أنت متأكد من استعادة كافة الإعدادات الافتراضية؟", "Voulez-vous réinitialiser tous les paramètres aux valeurs par défaut ?");
        put("msg.exit.title", "الخروج من البرنامج", "Quitter l'application");
        put("msg.exit.confirm", "هل تريد الخروج من برنامج توقيت المسجد؟", "Voulez-vous quitter Tawkit Desktop ?");
    }

    private static void put(String key, String ar, String fr) {
        AR_MAP.put(key, ar);
        FR_MAP.put(key, fr);
    }

    public static String get(String key) {
        if (LANG_FR.equalsIgnoreCase(currentLang)) {
            return FR_MAP.getOrDefault(key, key);
        }
        return AR_MAP.getOrDefault(key, key);
    }

    public static String getCurrentLang() {
        return currentLang;
    }

    public static void setLanguage(String lang) {
        if (LANG_FR.equalsIgnoreCase(lang)) {
            currentLang = LANG_FR;
        } else {
            currentLang = LANG_AR;
        }
    }

    public static boolean isArabic() {
        return LANG_AR.equalsIgnoreCase(currentLang);
    }

    public static boolean isFrench() {
        return LANG_FR.equalsIgnoreCase(currentLang);
    }
}
