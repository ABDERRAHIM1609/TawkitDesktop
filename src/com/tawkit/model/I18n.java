package com.tawkit.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Gère le bilinguisme (arabe / français) des textes de l'interface d'administration.
 *
 * Utilisation :  I18n.get("btn.save")  retourne le texte dans la langue choisie.
 * Chaque texte a une "clé" (ex : "btn.save") et deux traductions (arabe, français).
 */
public class I18n {

    public static final String LANG_AR = "ar";
    public static final String LANG_FR = "fr";

    // La langue actuellement choisie
    private static String langue = LANG_AR;

    // Table des textes : clé -> { texte arabe, texte français }
    private static final Map<String, String[]> TEXTES = new HashMap<>();

    // Ce bloc "static" s'exécute une seule fois, au premier chargement de la classe.
    // Il remplit la table des textes.
    static {
        // En-tête & Onglets
        ajouter("admin.title", "إعدادات برنامج توقيت المسجد - Tawkit Desktop", "Administration & Paramètres - Tawkit Desktop");
        ajouter("admin.subtitle", "التحكم في الشاشات، الأذان، الإقامة والميكروفون", "Contrôle des écrans TV, de l'Adhan, de l'Iqama et du microphone");
        ajouter("tab.mosque", "المسجد والإعلانات", "Mosquée & Annonces");
        ajouter("tab.schedule", "المواقيت والتقويم", "Horaires & Calendrier");
        ajouter("tab.iqama", "الإقامة ومدة الصلاة", "Iqama & Durée Prière");
        ajouter("tab.audio", "الميكروفون والصوت", "Microphone & Audio");

        // Langue
        ajouter("lang.label", "اللغة / Langue :", "Langue / اللغة :");

        // Onglet 1 : Mosquée & Annonces
        ajouter("mosque.identity", "هوية المسجد والاسم الرسمي", "Identité de la Mosquée");
        ajouter("mosque.name", "اسم المسجد :", "Nom de la mosquée :");
        ajouter("mosque.preview", "معاينة اسم المسجد على الشاشة :", "Aperçu du nom sur l'écran :");
        ajouter("quran.section", "الآيات القرآنية الكريمة المتغيرة تلقائياً (وسط الشاشة)", "Versets Coraniques en Rotation Automatique (Centre)");
        ajouter("quran.verse", "قائمة الآيات (مفصولة بـ |) :", "Liste des versets (séparés par |) :");
        ajouter("quran.presets", "آيات قرآنية مختارة :", "Versets coraniques prédéfinis :");
        ajouter("quran.add", "+ إضافة الآية", "+ Ajouter");
        ajouter("quran.preview", "معاينة الآية على الشاشة :", "Aperçu du verset :");
        ajouter("rotation.label", "مدة تبديل الآيات والأدعية تلقائياً :", "Durée de rotation (versets & invocations) :");
        ajouter("rotation.sec", "ثانية", "sec");
        ajouter("announcements.section", "شريط الأدعية والأحاديث والإعلانات (أسفل الشاشة)", "Bandeau d'Invocations, Hadiths & Annonces (Bas)");
        ajouter("announcements.quick", "إضافة سريعة :", "Ajout rapide :");
        ajouter("announcements.dua.mosque", "+ دعاء المسجد", "+ Dua Mosquée");
        ajouter("announcements.dua.dhikr", "+ دعاء الذكر", "+ Dua Dhikr");
        ajouter("announcements.hizb", "+ الحزب الراتب", "+ Hizb Rateb");
        ajouter("announcements.jumuaa", "+ صلاة الجمعة", "+ Prière Vendredi");
        ajouter("announcements.lesson", "+ درس ديني", "+ Cours religieux");
        ajouter("announcements.janaza", "+ صلاة جنازة", "+ Prière funéraire");
        ajouter("announcements.donation", "+ حملة تبرع", "+ Collecte de dons");
        ajouter("weather.title", "حالة الطقس ودرجات الحرارة", "Météo et Températures");
        ajouter("weather.current", "الحالية :", "Actuelle :");
        ajouter("weather.minmax", "الصغرى / الكبرى :", "Min / Max :");

        // Onglet 2 : Horaires & Calendrier
        ajouter("schedule.section", "ملف مواقيت الصلاة والتعديل اليدوي (دقائق)", "Horaires de Prière & Ajustement Manuel ( Décalage )");
        ajouter("city.csv", "المدينة / ملف المواقيت :", "Ville / Fichier d'horaires :");
        ajouter("today.times.title", "مواقيت اليوم وتعديل الدقائق يدوياً لكل صلاة (- / +) :", "Horaires du jour & décalage manuel en minutes (- / +) :");
        ajouter("offset.quick", "تعديل سريع للكل :", "Décalage global rapide :");
        ajouter("offset.reset", "0 د (إعادة ضبط)", "0 min (Reset)");
        ajouter("offset.unit", "د", "min");
        ajouter("calendar.section", "صلاة الضحى والتقويم الهجري", "Délai Duha & Calendrier Hégirien");
        ajouter("hijri.adj", "تعديل التاريخ الهجري (أيام) :", "Ajustement date Hégirienne (jours) :");
        ajouter("duha.offset", "وقت صلاة الضحى بعد الشروق (دقائق) :", "Délai prière Duha après Shuruq (min) :");
        ajouter("duha.preview", "وقت الضحى المحسوب :", "Heure du Duha calculée :");
        ajouter("clock.format", "صيغة عرض الساعة :", "Format d'affichage de l'horloge :");
        ajouter("clock.24h", "نظام 24 ساعة (مثال: 14:35)", "Format 24 heures (ex: 14:35)");
        ajouter("clock.12h", "نظام 12 ساعة (مثال: 2:35)", "Format 12 heures (ex: 2:35)");

        // Onglet 3 : Iqama & Durée de la Prière (écran noir)
        ajouter("iqama.apply.all", "تطبيق وقت انتظار الإقامة على جميع الصلوات (بعد الأذان) :", "Appliquer l'attente d'Iqama à toutes les prières (après l'Adhan) :");
        ajouter("iqama.min", "دقيقة", "min");
        ajouter("prayer.duration.section", "مدة الصلاة بعد الإقامة — شاشة سوداء بالكامل", "Durée de la Prière après l'Iqama — Interface Noire");
        ajouter("prayer.duration.label", "عداد الشاشة السوداء أثناء أداء الصلاة (بعد الإقامة) :", "Compteur d'écran noir pendant la prière (après l'Iqama) :");
        ajouter("prayer.duration.hint", "بعد رصد الإقامة بالميكروفون (أو انتهاء 10 دقائق)، تبقى الشاشة سوداء طوال هذه المدة ثم تعود للمواقيت.", "Après l'Iqama, l'écran reste 100 % noir avec ce compteur pendant la prière avant de revenir aux horaires.");

        // Onglet 4 : Audio & Micro
        ajouter("adhan.section", "مشغل الأذان الحقيقي (تكبيرتان)", "Lecteur d'Adhan Réel (Deux Takbîrs)");
        ajouter("adhan.file.info", "ملف الصوت : adhan.wav (تسجيل حقيقي نقي 44.1 kHz - تكبيرتان)", "Fichier audio : adhan.wav (Enregistrement réel 44.1 kHz - Deux Takbîrs)");
        ajouter("adhan.play", "▶ تشغيل صوت الأذان الحقيقي", "▶ Écouter l'Adhan réel");
        ajouter("adhan.stop", "■ إيقاف الصوت", "■ Arrêter l'audio");
        ajouter("voice.section", "الكشف الذكي عن صوت الإقامة بالميكروفون (معالجة الإشارة)", "Détection Vocale Intelligente de l'Iqama (Traitement du Signal)");
        ajouter("voice.enable", "تفعيل الكشف التلقائي عن صوت الإقامة عبر الميكروفون", "Activer la détection vocale de l'Iqama au micro");
        ajouter("voice.device", "جهاز الميكروفون (مدخل الصوت) :", "Périphérique d'entrée (Microphone) :");
        ajouter("voice.device.default", "الميكروفون الافتراضي للنظام", "Microphone par défaut du système");
        ajouter("voice.guard", "مهلة الأمان بعد الأذان (ثواني) :", "Délai de garde après l'Adhan (sec) :");
        ajouter("voice.guard.hint", "ثانية قبل تفعيل الميكروفون", "sec avant activation du micro");
        ajouter("voice.threshold", "حساسية الميكروفون الدنيا (عتبة RMS) :", "Sensibilité minimale (Seuil RMS) :");
        ajouter("voice.live", "الصوت البشري المصفّى (300-3400 Hz) :", "Voix filtrée en direct (300-3400 Hz) :");
        ajouter("voice.confirm.label", "تأكيد الإقامة والضوضاء المحيطة :", "Confirmation Iqama & Bruit ambiant :");
        ajouter("btn.mic.test", "بدء اختبار الميكروفون الذكي", "Tester le microphone intelligent");
        ajouter("btn.mic.stop", "إيقاف اختبار الميكروفون", "Arrêter le test du microphone");
        ajouter("mic.inactive", "الميكروفون غير نشط (اضغط بدء الاختبار)", "Micro inactif (cliquez sur Tester)");
        ajouter("mic.active", "صوت مصفّى : ", "RMS vocal : ");
        ajouter("mic.exceeded", " [✓ صوت بشري جهوري مكتشف!]", " [✓ VOIX HUMAINE DÉTECTÉE]");
        ajouter("mic.noise.ignored", " [✗ همس أو ضجيج عابر تم تجاهله]", " [✗ Chuchotement / bruit ignoré]");
        ajouter("mic.ambient.info", "تأكيد الإقامة : %d%%  |  ضوضاء القاعة : %d  |  العتبة الديناميكية : %d", "Confirmation : %d%%  |  Bruit ambiant : %d  |  Seuil dynamique : %d");
        ajouter("voice.advanced.show", "⚙ خيارات متقدمة ▸", "⚙ Options avancées ▸");
        ajouter("voice.advanced.hide", "⚙ خيارات متقدمة ▾", "⚙ Options avancées ▾");
        ajouter("voice.pause.label", "مهلة التوقف للتنفس بين جمل الإقامة :", "Tolérance de pause entre phrases :");
        ajouter("voice.pause.hint", "ثانية (بعدها تعود النسبة إلى 0%)", "sec (au-delà, retour progressif à 0%)");

        // Boutons généraux
        ajouter("btn.save", "حفظ وتطبيق التغييرات", "Enregistrer & Appliquer");
        ajouter("btn.cancel", "إلغاء", "Annuler");
        ajouter("btn.defaults", "استعادة الافتراضيات", "Restaurer par défaut");
        ajouter("btn.simulate", "تجربة الأذان والإقامة الآن", "Simuler Adhan & Iqama");
        ajouter("btn.simulate.tip", "تشغيل أذان تجريبي والانتقال لشاشة الانتظار لاختبار النظام", "Déclenche le cycle complet pour tester l'installation");

        // Messages d'alerte
        ajouter("msg.saved.title", "تم الحفظ بنجاح", "Configuration enregistrée");
        ajouter("msg.saved.body", "تم حفظ وتطبيق جميع الإعدادات بنجاح!", "Tous les paramètres ont été enregistrés et appliqués !");
        ajouter("msg.reset.title", "استعادة الافتراضيات", "Réinitialisation");
        ajouter("msg.reset.confirm", "هل أنت متأكد من استعادة كافة الإعدادات الافتراضية؟", "Voulez-vous réinitialiser tous les paramètres aux valeurs par défaut ?");
        ajouter("msg.exit.title", "الخروج من البرنامج", "Quitter l'application");
        ajouter("msg.exit.confirm", "هل تريد الخروج من برنامج توقيت المسجد؟", "Voulez-vous quitter Tawkit Desktop ?");
    }

    private static void ajouter(String cle, String arabe, String francais) {
        TEXTES.put(cle, new String[] { arabe, francais });
    }

    /**
     * Retourne le texte correspondant à la clé, dans la langue choisie.
     * Si la clé n'existe pas, on retourne la clé elle-même (pour voir l'oubli à l'écran).
     */
    public static String get(String cle) {
        String[] textes = TEXTES.get(cle);
        if (textes == null) {
            return cle;
        }
        return isFrench() ? textes[1] : textes[0];
    }

    public static void setLanguage(String lang) {
        if (LANG_FR.equalsIgnoreCase(lang)) {
            langue = LANG_FR;
        } else {
            langue = LANG_AR;
        }
    }

    public static boolean isArabic() {
        return langue.equals(LANG_AR);
    }

    public static boolean isFrench() {
        return langue.equals(LANG_FR);
    }
}
