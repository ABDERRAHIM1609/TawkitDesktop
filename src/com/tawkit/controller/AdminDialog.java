package com.tawkit.controller;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.MainFrame;
import com.tawkit.view.Polices;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

/**
 * La fenêtre d'administration (F12) : on y règle tous les paramètres du programme.
 * Elle est bilingue (arabe / français) et contient 4 onglets :
 *   1. Mosquée & annonces   2. Horaires & calendrier   3. Minuteurs d'Iqama   4. Microphone & audio
 *
 * Quand on clique sur "Enregistrer", les valeurs des champs sont copiées dans le ConfigManager
 * (méthode saveAndApply), puis le tableau de bord est rafraîchi.
 */
public class AdminDialog extends JDialog {

    private final MainFrame mainFrame;
    private final ConfigManager configManager;
    private final CsvScheduleLoader scheduleLoader;
    private final TimeCheckService timeCheckService;
    private final PrayerStateController prayerStateController;

    // Couleurs
    private static final Color COLOR_CRIMSON_DARK = new Color(75, 8, 16);
    private static final Color COLOR_CRIMSON_DEEP = new Color(45, 4, 9);
    private static final Color COLOR_GOLD = new Color(212, 175, 55);
    private static final Color COLOR_AMBER = new Color(255, 205, 90);
    private static final Color COLOR_BG_LIGHT = new Color(248, 249, 250);
    private static final Color COLOR_BORDER = new Color(220, 224, 230);
    private static final Color COLOR_GREEN = new Color(34, 139, 34);

    // Pour chaque fichier d'horaires : { nom du fichier, texte si arabe, texte si français }
    private static final String[][] VILLES = {
        { "horaires_casablanca.csv", "الدار البيضاء (Casablanca)", "Casablanca (الدار البيضاء)" },
        { "horaires_rabat.csv", "الرباط - العاصمة (Rabat)", "Rabat - Capitale (الرباط)" },
        { "horaires_fes.csv", "فاس (Fès)", "Fès (فاس)" },
        { "horaires_marrakech.csv", "مراكش (Marrakech)", "Marrakech (مراكش)" },
        { "horaires_tanger.csv", "طنجة (Tanger)", "Tanger (طنجة)" },
        { "horaires_agadir.csv", "أكادير (Agadir)", "Agadir (أكادير)" },
        { "horaires_tiznit.csv", "تيزنيت (Tiznit)", "Tiznit (تيزنيت)" },
        { "horaires_alhoceima.csv", "الحسيمة (Al Hoceïma)", "Al Hoceïma (الحسيمة)" },
        { "horaires_oujda.csv", "وجدة (Oujda)", "Oujda (وجدة)" },
        { "horaires_ville.csv", "تقويم عام (المغرب)", "Calendrier général (المغرب)" },
    };

    // Les 6 horaires affichés dans l'onglet 2 : { nom de la prière, nom latin affiché }
    private static final String[][] HORAIRES_AFFICHES = {
        { DailyPrayerTimes.FAJR, "Fajr" },
        { DailyPrayerTimes.CHOUROUQ, "Shuruq" },
        { DailyPrayerTimes.DOHR, "Dohr" },
        { DailyPrayerTimes.ASR, "Asr" },
        { DailyPrayerTimes.MAGHRIB, "Maghrib" },
        { DailyPrayerTimes.ICHA, "Icha" },
    };

    // Annonces & invocations rapides (boutons de l'onglet 1) : { clé du texte du bouton, texte ajouté }
    private static final String[][] ANNONCES_RAPIDES = {
        { "announcements.dua.mosque", "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ" },
        { "announcements.dua.dhikr", "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ" },
        { "announcements.hizb", "قراءة الحزب الراتب جماعة بعد صلاتي الصبح والمغرب (سنة مساجد المملكة المغربية)" },
        { "announcements.jumuaa", "خطبة وصلاة الجمعة تبدأ على الساعة 13:00 برحاب المسجد" },
        { "announcements.lesson", "درس في الفقه والحديث الشريف وفق المذهب المالكي بعد صلاة المغرب" },
        { "announcements.janaza", "صلاة الجنازة بعد صلاة الظهر مباشرة" },
        { "announcements.donation", "حملة تبرعات لصالح صيانة مرافق المسجد" },
    };

    private JComboBox<String> langComboBox;
    private JTabbedPane tabbedPane;

    // Onglet 1 : Mosquée, Versets & Invocations/Annonces
    private JTextField mosqueNameField;
    private JTextArea quranVerseArea;
    private JSpinner rotationSecondsSpinner;
    private JTextField weatherTempField;
    private JTextField weatherMinMaxField;
    private JTextArea announcementArea;

    // Onglet 2 : Horaires & Calendrier
    private JComboBox<String> csvFilesCombo;
    private JPanel todayScheduleGrid;
    private JSpinner[] prayerOffsetSpinners;
    private JLabel[] prayerPreviewLabels;
    private JSpinner hijriSpinner;
    private JSpinner duhaOffsetSpinner;
    private JLabel duhaPreviewLabel;
    private JRadioButton clock24Radio;

    // Onglet 3 : Minuteurs d'Iqama & Durée de la Prière (écran noir)
    private JSpinner[] iqamaSpinners;
    private JSpinner prayerDurationSpinner;

    // Onglet 4 : Microphone & Audio
    private AdhanAudioPlayer previewAudioPlayer;
    private JButton playAdhanPreviewButton;
    private JProgressBar adhanProgressBar;
    private Timer adhanProgressTimer;

    private JCheckBox voiceEnabledCheck;
    private JComboBox<String> micDeviceCombo;
    private JSpinner guardDelaySpinner;
    private JSpinner pauseHoldSpinner;
    private JSlider thresholdSlider;
    private JProgressBar micLiveProgressBar;
    private JProgressBar micConfirmProgressBar;
    private JButton micTestButton;
    private IqamaVoiceDetector testVoiceDetector;
    private Timer micLevelTimer;

    public AdminDialog(MainFrame parent, ConfigManager configManager,
                       CsvScheduleLoader scheduleLoader, TimeCheckService timeCheckService,
                       PrayerStateController prayerStateController) {
        super(parent, I18n.get("admin.title"), true);
        this.mainFrame = parent;
        this.configManager = configManager;
        this.scheduleLoader = scheduleLoader;
        this.timeCheckService = timeCheckService;
        this.prayerStateController = prayerStateController;

        setSize(880, 720);
        setMinimumSize(new Dimension(820, 660));
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(0, 0));

        buildUI();

        // Quand on ferme la fenêtre avec la croix, on coupe les sons et le micro
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                stopAllAudio();
            }
        });
    }

    /**
     * Construit (ou reconstruit, après un changement de langue) toute la fenêtre.
     */
    private void buildUI() {
        stopAllAudio();
        getContentPane().removeAll();

        add(buildHeaderBanner(), BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(Polices.texte(Font.BOLD, 14));
        tabbedPane.setBackground(Color.WHITE);
        tabbedPane.addTab(I18n.get("tab.mosque"), buildTab1MosqueAndAnnouncements());
        tabbedPane.addTab(I18n.get("tab.schedule"), buildTab2ScheduleAndCalendar());
        tabbedPane.addTab(I18n.get("tab.iqama"), buildTab3IqamaTimers());
        tabbedPane.addTab(I18n.get("tab.audio"), buildTab4MicrophoneAndAudio());
        add(tabbedPane, BorderLayout.CENTER);

        add(buildBottomButtonsPanel(), BorderLayout.SOUTH);

        // Arabe : l'interface se lit de droite à gauche ; français : de gauche à droite
        applyComponentOrientation(I18n.isArabic() ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT);

        setTitle(I18n.get("admin.title"));
        revalidate();
        repaint();
    }

    // ================= En-tête (titre + choix de la langue) =================
    private JPanel buildHeaderBanner() {
        JPanel header = new JPanel(new BorderLayout(15, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, COLOR_CRIMSON_DARK, getWidth(), getHeight(), COLOR_CRIMSON_DEEP));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(COLOR_GOLD); // petit liseré doré en bas
                g2.fillRect(0, getHeight() - 2, getWidth(), 2);
                g2.dispose();
            }
        };
        header.setBorder(new EmptyBorder(14, 22, 14, 22));

        // Titre et sous-titre
        JLabel mainTitle = new JLabel("🕌 " + I18n.get("admin.title"));
        mainTitle.setFont(Polices.arabe(Font.BOLD, 22));
        mainTitle.setForeground(COLOR_AMBER);

        String moroccoSubtitle = I18n.isFrench()
                ? "Royaume du Maroc • Ministère des Habous et des Affaires Islamiques"
                : "المملكة المغربية  •  وزارة الأوقاف والشؤون الإسلامية";
        JLabel subTitle = new JLabel(moroccoSubtitle + "  —  " + I18n.get("admin.subtitle"));
        subTitle.setFont(Polices.texte(Font.PLAIN, 13));
        subTitle.setForeground(new Color(235, 220, 195));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        titleBox.add(mainTitle);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subTitle);

        // Choix de la langue
        JLabel langLabel = new JLabel(I18n.get("lang.label"));
        langLabel.setFont(Polices.texte(Font.BOLD, 13));
        langLabel.setForeground(Color.WHITE);

        langComboBox = new JComboBox<>(new String[] { "العربية (Arabic)", "Français (French)" });
        langComboBox.setSelectedIndex(I18n.isArabic() ? 0 : 1);
        langComboBox.setFont(Polices.texte(Font.BOLD, 13));
        langComboBox.setBackground(Color.WHITE);
        langComboBox.setFocusable(false);
        langComboBox.addActionListener(e -> onLanguageChanged());

        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.TRAILING, 12, 6));
        rightBox.setOpaque(false);
        rightBox.add(langLabel);
        rightBox.add(langComboBox);

        header.add(titleBox, BorderLayout.LINE_START);
        header.add(rightBox, BorderLayout.LINE_END);
        return header;
    }

    /**
     * Quand on change la langue dans la liste : on la mémorise et on reconstruit la fenêtre.
     */
    private void onLanguageChanged() {
        boolean versFrancais = (langComboBox.getSelectedIndex() == 1);
        if (versFrancais != I18n.isFrench()) {
            configManager.setAppLanguage(versFrancais ? I18n.LANG_FR : I18n.LANG_AR);
            buildUI();
        }
    }

    // ================= ONGLET 1 : Mosquée & Annonces =================
    private JScrollPane buildTab1MosqueAndAnnouncements() {
        JPanel page = creerPageOnglet();

        // 1. Nom de la mosquée, avec aperçu de ce qui sera affiché à l'écran
        JPanel carteMosquee = createCardPanel(I18n.get("mosque.identity"));
        carteMosquee.setLayout(new GridBagLayout());

        mosqueNameField = new JTextField(configManager.getMosqueName(), 25);
        mosqueNameField.setFont(Polices.arabe(Font.BOLD, 20));
        mosqueNameField.setForeground(new Color(60, 10, 15));
        JLabel apercuMosquee = creerApercu(configManager.getMosqueName(), 24, COLOR_GOLD, new Color(55, 6, 12), COLOR_GOLD);
        mosqueNameField.addCaretListener(e -> apercuMosquee.setText(mosqueNameField.getText().trim()));

        ajouterLigne(carteMosquee, 0, I18n.get("mosque.name"), mosqueNameField, 0.25);
        ajouterLigne(carteMosquee, 1, I18n.get("mosque.preview"), apercuMosquee, 0.25);
        page.add(carteMosquee);
        page.add(Box.createVerticalStrut(14));

        // 2. Versets coraniques en rotation automatique + réglage de la durée (10 s par défaut)
        JPanel carteVerset = createCardPanel(I18n.get("quran.section"));
        carteVerset.setLayout(new GridBagLayout());

        String[] versetsPrets = {
            "﴿ إِنَّ ٱلصَّلَوٰةَ كَانَتْ عَلَى ٱلْمُؤْمِنِينَ كِتَٰبًا مَّوْقُوتًا ﴾",
            "﴿ وَمَن يُؤْمِن بِٱللَّهِ يَهْدِ قَلْبَهُۥ ﴾",
            "﴿ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ ﴾",
            "﴿ وَأَقِمِ ٱلصَّلَوٰةَ إِنَّ ٱلصَّلَوٰةَ تَنْهَىٰ عَنِ ٱلْفَحْشَآءِ وَٱلْمُنكَرِ ﴾",
            "﴿ حَافِظُوا عَلَى الصَّلَوَاتِ وَالصَّلَاةِ الْوُسْطَىٰ وَقُومُوا لِلَّهِ قَانِتِينَ ﴾",
            "﴿ إِنَّمَا يَعْمُرُ مَسَاجِدَ اللَّهِ مَنْ آمَنَ بِاللَّهِ وَالْيَوْمِ الْآخِرِ وَأَقَامَ الصَّلَاةَ ﴾",
            "﴿ رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي رَبَّنَا وَتَقَبَّلْ دُعَاءِ ﴾",
            "﴿ وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ وَإِنَّهَا لَكَبِيرَةٌ إِلَّا عَلَى الْخَاشِعِينَ ﴾",
            "﴿ فِي بُيُوتٍ أَذِنَ اللَّهُ أَن تُرْفَعَ وَيُذْكَرَ فِيهَا اسْمُهُ ﴾",
            "﴿ قَدْ أَفْلَحَ الْمُؤْمِنُونَ ۝ الَّذِينَ هُمْ فِي صَلَاتِهِمْ خَاشِعُونَ ﴾",
            "﴿ وَأْمُرْ أَهْلَكَ بِالصَّلَاةِ وَاصْطَبِرْ عَلَيْهَا ﴾",
            "﴿ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ ﴾"
        };
        JComboBox<String> versetsCombo = new JComboBox<>(versetsPrets);
        versetsCombo.setFont(Polices.arabe(Font.BOLD, 16));

        JButton btnAjouterVerset = createMiniButton(I18n.get("quran.add"));
        btnAjouterVerset.setFont(Polices.texte(Font.BOLD, 12));
        btnAjouterVerset.addActionListener(e -> {
            String choisi = (String) versetsCombo.getSelectedItem();
            if (choisi != null) {
                appendQuranVerse(choisi);
            }
        });

        JPanel ligneChoixVerset = new JPanel(new BorderLayout(8, 0));
        ligneChoixVerset.setOpaque(false);
        ligneChoixVerset.add(versetsCombo, BorderLayout.CENTER);
        ligneChoixVerset.add(btnAjouterVerset, BorderLayout.LINE_END);

        quranVerseArea = new JTextArea(configManager.getQuranVerse(), 3, 25);
        quranVerseArea.setFont(Polices.arabe(Font.PLAIN, 17));
        quranVerseArea.setLineWrap(true);
        quranVerseArea.setWrapStyleWord(true);
        quranVerseArea.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));

        JLabel apercuVerset = creerApercu(extrairePremierElement(configManager.getQuranVerse()),
                21, COLOR_AMBER, new Color(40, 5, 10), new Color(212, 175, 55, 120));
        quranVerseArea.addCaretListener(e -> apercuVerset.setText(extrairePremierElement(quranVerseArea.getText())));
        versetsCombo.addActionListener(e -> {
            String choisi = (String) versetsCombo.getSelectedItem();
            if (choisi != null) {
                apercuVerset.setText(choisi);
            }
        });

        // Réglage de la durée de rotation automatique (versets + invocations, 10 s par défaut)
        rotationSecondsSpinner = new JSpinner(new SpinnerNumberModel(configManager.getRotationSeconds(), 3, 300, 1));
        rotationSecondsSpinner.setFont(Polices.texte(Font.BOLD, 14));
        rotationSecondsSpinner.setPreferredSize(new Dimension(72, 28));

        JPanel ligneRotation = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        ligneRotation.setOpaque(false);
        ligneRotation.add(rotationSecondsSpinner);
        ligneRotation.add(new JLabel(I18n.get("rotation.sec")));
        for (int secPreset : new int[] { 5, 10, 15, 30 }) {
            JButton btnSec = createMiniButton(secPreset + "s");
            btnSec.addActionListener(e -> rotationSecondsSpinner.setValue(secPreset));
            ligneRotation.add(btnSec);
        }

        ajouterLigne(carteVerset, 0, I18n.get("quran.presets"), ligneChoixVerset, 0.25);
        ajouterLigne(carteVerset, 1, I18n.get("quran.verse"), new JScrollPane(quranVerseArea), 0.25);
        ajouterLigne(carteVerset, 2, I18n.get("quran.preview"), apercuVerset, 0.25);
        ajouterLigne(carteVerset, 3, I18n.get("rotation.label"), ligneRotation, 0.25);
        page.add(carteVerset);
        page.add(Box.createVerticalStrut(14));

        // 3. Météo
        JPanel carteMeteo = createCardPanel(I18n.get("weather.title"));
        carteMeteo.setLayout(new GridBagLayout());

        weatherTempField = new JTextField(configManager.getWeatherTemp(), 6);
        weatherTempField.setFont(Polices.texte(Font.BOLD, 15));
        weatherMinMaxField = new JTextField(configManager.getWeatherMinMax(), 8);
        weatherMinMaxField.setFont(Polices.texte(Font.BOLD, 15));

        JPanel ligneMeteo = new JPanel(new FlowLayout(FlowLayout.LEADING, 12, 0));
        ligneMeteo.setOpaque(false);
        ligneMeteo.add(weatherTempField);
        ligneMeteo.add(new JLabel(I18n.get("weather.minmax")));
        ligneMeteo.add(weatherMinMaxField);

        ajouterLigne(carteMeteo, 0, I18n.get("weather.current"), ligneMeteo, 0.25);
        page.add(carteMeteo);
        page.add(Box.createVerticalStrut(14));

        // 4. Annonces du bandeau : boutons d'ajout rapide + zone de texte
        JPanel carteAnnonces = createCardPanel(I18n.get("announcements.section"));
        carteAnnonces.setLayout(new BorderLayout(8, 8));

        JPanel boutonsRapides = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 4));
        boutonsRapides.setOpaque(false);
        boutonsRapides.add(new JLabel(I18n.get("announcements.quick")));
        for (String[] annonce : ANNONCES_RAPIDES) {
            String texteAjoute = annonce[1];
            JButton bouton = createMiniButton(I18n.get(annonce[0]));
            bouton.addActionListener(e -> appendAnnouncement(texteAjoute));
            boutonsRapides.add(bouton);
        }

        announcementArea = new JTextArea(configManager.getAnnouncementText(), 3, 25);
        announcementArea.setFont(Polices.arabe(Font.PLAIN, 17));
        announcementArea.setLineWrap(true);
        announcementArea.setWrapStyleWord(true);
        announcementArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        carteAnnonces.add(boutonsRapides, BorderLayout.NORTH);
        carteAnnonces.add(new JScrollPane(announcementArea), BorderLayout.CENTER);
        page.add(carteAnnonces);

        return new JScrollPane(page);
    }

    /**
     * Ajoute un verset coranique à la liste (séparateur "|").
     */
    private void appendQuranVerse(String verse) {
        String actuel = quranVerseArea.getText().trim();
        if (actuel.isEmpty()) {
            quranVerseArea.setText(verse);
        } else if (!actuel.contains(verse)) {
            quranVerseArea.setText(actuel + "  |  " + verse);
        }
    }

    private static String extrairePremierElement(String texteComplet) {
        if (texteComplet == null) {
            return "";
        }
        for (String morceau : texteComplet.split("\\|")) {
            String propre = morceau.trim();
            if (!propre.isEmpty()) {
                return propre;
            }
        }
        return "";
    }

    /**
     * Ajoute une annonce à la fin du texte (les annonces sont séparées par "|").
     */
    private void appendAnnouncement(String text) {
        String actuel = announcementArea.getText().trim();
        if (actuel.isEmpty()) {
            announcementArea.setText(text);
        } else {
            announcementArea.setText(actuel + "  |  " + text);
        }
    }

    /**
     * Un cadre sombre qui montre à quoi ressemblera un texte sur l'écran de la mosquée.
     */
    private JLabel creerApercu(String texte, int taille, Color couleurTexte, Color fond, Color couleurBordure) {
        JLabel apercu = new JLabel(texte, SwingConstants.CENTER);
        apercu.setFont(Polices.arabe(Font.BOLD, taille));
        apercu.setForeground(couleurTexte);
        apercu.setOpaque(true);
        apercu.setBackground(fond);
        apercu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(couleurBordure, 1, true),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        return apercu;
    }

    // ================= ONGLET 2 : Horaires & Calendrier =================
    private JScrollPane buildTab2ScheduleAndCalendar() {
        JPanel page = creerPageOnglet();

        // 1. Choix du fichier CSV/XML (la ville) + ajustement manuel en minutes de chaque prière
        JPanel carteCsv = createCardPanel(I18n.get("schedule.section"));
        carteCsv.setLayout(new BorderLayout(10, 10));

        todayScheduleGrid = new JPanel(new GridLayout(1, HORAIRES_AFFICHES.length, 8, 0));
        todayScheduleGrid.setOpaque(false);

        prayerOffsetSpinners = new JSpinner[HORAIRES_AFFICHES.length];
        prayerPreviewLabels = new JLabel[HORAIRES_AFFICHES.length];

        for (int i = 0; i < HORAIRES_AFFICHES.length; i++) {
            String clePriere = HORAIRES_AFFICHES[i][0];
            String nomLatinTxt = HORAIRES_AFFICHES[i][1];

            JLabel nomArabe = new JLabel(DailyPrayerTimes.getArabicName(clePriere), SwingConstants.CENTER);
            nomArabe.setAlignmentX(0.5f);
            nomArabe.setFont(Polices.arabe(Font.BOLD, 18));
            nomArabe.setForeground(COLOR_CRIMSON_DARK);

            JLabel nomLatin = new JLabel(nomLatinTxt, SwingConstants.CENTER);
            nomLatin.setAlignmentX(0.5f);
            nomLatin.setFont(Polices.texte(Font.PLAIN, 11));
            nomLatin.setForeground(Color.GRAY);

            JLabel heureLabel = new JLabel("--:--", SwingConstants.CENTER);
            heureLabel.setAlignmentX(0.5f);
            heureLabel.setFont(Polices.texte(Font.BOLD, 16));
            prayerPreviewLabels[i] = heureLabel;

            int decalageActuel = configManager.getPrayerOffsetMinutes(clePriere);
            JSpinner spinnerOffset = new JSpinner(new SpinnerNumberModel(decalageActuel, -720, 720, 1));
            spinnerOffset.setFont(Polices.texte(Font.BOLD, 13));
            spinnerOffset.setMaximumSize(new Dimension(78, 28));
            spinnerOffset.setAlignmentX(0.5f);
            spinnerOffset.addChangeListener(e -> refreshSchedulePreviewGrid());
            prayerOffsetSpinners[i] = spinnerOffset;

            JLabel uniteLbl = new JLabel(I18n.get("offset.unit") + " (-/+)", SwingConstants.CENTER);
            uniteLbl.setAlignmentX(0.5f);
            uniteLbl.setFont(Polices.texte(Font.PLAIN, 11));
            uniteLbl.setForeground(Color.GRAY);

            JPanel puce = new JPanel();
            puce.setLayout(new BoxLayout(puce, BoxLayout.Y_AXIS));
            puce.setBackground(Color.WHITE);
            puce.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                    BorderFactory.createEmptyBorder(6, 6, 8, 6)));
            puce.add(nomArabe);
            puce.add(nomLatin);
            puce.add(Box.createVerticalStrut(4));
            puce.add(heureLabel);
            puce.add(Box.createVerticalStrut(6));
            puce.add(spinnerOffset);
            puce.add(Box.createVerticalStrut(2));
            puce.add(uniteLbl);
            todayScheduleGrid.add(puce);
        }

        csvFilesCombo = new JComboBox<>(scanAvailableCsvFiles());
        csvFilesCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value != null) {
                    label.setText(getMoroccanCityLabel((String) value));
                }
                return label;
            }
        });
        csvFilesCombo.setSelectedItem(configManager.getCityCsv());
        csvFilesCombo.setFont(Polices.texte(Font.BOLD, 13));
        csvFilesCombo.addActionListener(e -> refreshSchedulePreviewGrid());

        JPanel ligneCsv = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        ligneCsv.setOpaque(false);
        ligneCsv.add(new JLabel(I18n.get("city.csv")));
        ligneCsv.add(csvFilesCombo);

        // Boutons rapides pour décaler tous les horaires d'un coup (ex: +60 min GMT+1, -1/+1 min, ou Reset 0)
        JPanel barreDecalageRapide = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 2));
        barreDecalageRapide.setOpaque(false);
        barreDecalageRapide.add(new JLabel(I18n.get("offset.quick")));

        JButton btnResetZero = createMiniButton(I18n.get("offset.reset"));
        btnResetZero.addActionListener(e -> appliquerDecalageGlobalFixe(0));
        barreDecalageRapide.add(btnResetZero);

        JButton btnMoins60 = createMiniButton("-60 " + I18n.get("offset.unit"));
        btnMoins60.addActionListener(e -> appliquerDecalageGlobalFixe(-60));
        barreDecalageRapide.add(btnMoins60);

        JButton btnPlus60 = createMiniButton("+60 " + I18n.get("offset.unit") + " (GMT+1)");
        btnPlus60.addActionListener(e -> appliquerDecalageGlobalFixe(60));
        barreDecalageRapide.add(btnPlus60);

        JButton btnMoins1 = createMiniButton("-1 " + I18n.get("offset.unit"));
        btnMoins1.addActionListener(e -> ajouterDecalageGlobalRelatif(-1));
        barreDecalageRapide.add(btnMoins1);

        JButton btnPlus1 = createMiniButton("+1 " + I18n.get("offset.unit"));
        btnPlus1.addActionListener(e -> ajouterDecalageGlobalRelatif(1));
        barreDecalageRapide.add(btnPlus1);

        JPanel hautCarte = new JPanel();
        hautCarte.setLayout(new BoxLayout(hautCarte, BoxLayout.Y_AXIS));
        hautCarte.setOpaque(false);
        hautCarte.add(ligneCsv);
        hautCarte.add(Box.createVerticalStrut(4));
        hautCarte.add(barreDecalageRapide);

        JPanel apercuHoraires = new JPanel(new BorderLayout(5, 5));
        apercuHoraires.setOpaque(false);
        apercuHoraires.add(new JLabel(I18n.get("today.times.title")), BorderLayout.NORTH);
        apercuHoraires.add(todayScheduleGrid, BorderLayout.CENTER);

        carteCsv.add(hautCarte, BorderLayout.NORTH);
        carteCsv.add(apercuHoraires, BorderLayout.CENTER);

        page.add(carteCsv);
        page.add(Box.createVerticalStrut(14));

        // 2. Décalage de la date hégirienne et délai du Duha
        JPanel carteCalendrier = createCardPanel(I18n.get("calendar.section"));
        carteCalendrier.setLayout(new GridBagLayout());

        hijriSpinner = new JSpinner(new SpinnerNumberModel(configManager.getHijriAdjustment(), -2, 2, 1));
        hijriSpinner.setFont(Polices.texte(Font.BOLD, 14));

        duhaOffsetSpinner = new JSpinner(new SpinnerNumberModel(configManager.getDuhaOffset(), 5, 45, 1));
        duhaOffsetSpinner.setFont(Polices.texte(Font.BOLD, 14));
        duhaPreviewLabel = new JLabel();
        duhaPreviewLabel.setFont(Polices.texte(Font.BOLD, 14));
        duhaPreviewLabel.setForeground(COLOR_GREEN);
        updateDuhaPreview();
        duhaOffsetSpinner.addChangeListener(e -> updateDuhaPreview());

        JPanel ligneDuha = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        ligneDuha.setOpaque(false);
        ligneDuha.add(duhaOffsetSpinner);
        ligneDuha.add(new JLabel(I18n.get("iqama.min")));
        ligneDuha.add(duhaPreviewLabel);

        ajouterLigne(carteCalendrier, 0, I18n.get("hijri.adj"), hijriSpinner, 0.35);
        ajouterLigne(carteCalendrier, 1, I18n.get("duha.offset"), ligneDuha, 0.35);
        page.add(carteCalendrier);
        page.add(Box.createVerticalStrut(14));

        // 3. Format de l'horloge (24 h ou 12 h)
        JPanel carteHorloge = createCardPanel(I18n.get("clock.format"));
        carteHorloge.setLayout(new FlowLayout(FlowLayout.LEADING, 20, 8));

        clock24Radio = new JRadioButton(I18n.get("clock.24h"), configManager.isClock24h());
        JRadioButton clock12Radio = new JRadioButton(I18n.get("clock.12h"), !configManager.isClock24h());
        clock24Radio.setFont(Polices.texte(Font.PLAIN, 14));
        clock12Radio.setFont(Polices.texte(Font.PLAIN, 14));
        clock24Radio.setOpaque(false);
        clock12Radio.setOpaque(false);

        ButtonGroup groupe = new ButtonGroup(); // un seul des deux boutons peut être coché
        groupe.add(clock24Radio);
        groupe.add(clock12Radio);
        carteHorloge.add(clock24Radio);
        carteHorloge.add(clock12Radio);

        page.add(carteHorloge);
        refreshSchedulePreviewGrid();
        return new JScrollPane(page);
    }

    private void appliquerDecalageGlobalFixe(int minutes) {
        if (prayerOffsetSpinners == null) {
            return;
        }
        for (JSpinner sp : prayerOffsetSpinners) {
            sp.setValue(minutes);
        }
    }

    private void ajouterDecalageGlobalRelatif(int deltaMinutes) {
        if (prayerOffsetSpinners == null) {
            return;
        }
        for (JSpinner sp : prayerOffsetSpinners) {
            int val = (Integer) sp.getValue();
            int nouveau = Math.max(-720, Math.min(720, val + deltaMinutes));
            sp.setValue(nouveau);
        }
    }

    private DailyPrayerTimes getPreviewBaseSchedule() {
        String csvChoisi = (csvFilesCombo != null) ? (String) csvFilesCombo.getSelectedItem() : null;
        CsvScheduleLoader loader = scheduleLoader;
        if (csvChoisi != null && !csvChoisi.equals(configManager.getCityCsv())) {
            loader = new CsvScheduleLoader(new File("resources/horaires", csvChoisi));
        }
        return loader.getTodaySchedule();
    }

    /**
     * Affiche l'heure du Duha qui résulte du Chourouq (ajusté) + le délai choisi.
     */
    private void updateDuhaPreview() {
        if (duhaOffsetSpinner == null || duhaPreviewLabel == null) {
            return;
        }
        int delai = (Integer) duhaOffsetSpinner.getValue();
        int offsetChourouq = (prayerOffsetSpinners != null && prayerOffsetSpinners.length > 1)
                ? (Integer) prayerOffsetSpinners[1].getValue()
                : configManager.getPrayerOffsetMinutes(DailyPrayerTimes.CHOUROUQ);
        String heureDuha = getPreviewBaseSchedule().getChourouq()
                .plusMinutes(offsetChourouq)
                .plusMinutes(Math.max(5, delai))
                .toString();
        duhaPreviewLabel.setText(" → " + I18n.get("duha.preview") + " " + heureDuha);
    }

    /**
     * Met à jour en direct les 6 horaires d'aujourd'hui selon la ville et les décalages en minutes.
     */
    private void refreshSchedulePreviewGrid() {
        if (prayerPreviewLabels == null || prayerOffsetSpinners == null) {
            return;
        }
        DailyPrayerTimes aujourdhuiBrut = getPreviewBaseSchedule();

        for (int i = 0; i < HORAIRES_AFFICHES.length; i++) {
            String clePriere = HORAIRES_AFFICHES[i][0];
            int decalage = (Integer) prayerOffsetSpinners[i].getValue();
            String heureFinale = aujourdhuiBrut.getTime(clePriere).plusMinutes(decalage).toString();

            prayerPreviewLabels[i].setText(heureFinale);
            prayerPreviewLabels[i].setForeground(decalage != 0 ? COLOR_GREEN : Color.BLACK);
        }
        updateDuhaPreview();
    }

    /**
     * Le nom de la ville correspondant à un fichier CSV ou XML.
     * Si l'utilisateur a ajouté manuellement un nouveau fichier (ex: "tiznit_mois.xml" ou "horaires_tetouan.csv"),
     * son nom est nettoyé et formaté automatiquement.
     */
    private static String getMoroccanCityLabel(String fichier) {
        for (String[] ville : VILLES) {
            if (ville[0].equalsIgnoreCase(fichier)) {
                return I18n.isFrench() ? ville[2] : ville[1];
            }
        }

        String min = fichier.toLowerCase();
        boolean estXml = min.endsWith(".xml");
        String suffixeFormat = estXml ? " [XML]" : "";

        if (min.contains("tiznit")) {
            return (I18n.isFrench() ? "Tiznit (تيزنيت)" : "تيزنيت (Tiznit)") + suffixeFormat;
        }
        if (min.contains("hoceima") || min.contains("houceima") || min.contains("hociema")) {
            return (I18n.isFrench() ? "Al Hoceïma (الحسيمة)" : "الحسيمة (Al Hoceïma)") + suffixeFormat;
        }

        // Formatage propre d'un nom de fichier ajouté manuellement (ex: "horaires_tetouan.xml" -> "Tetouan [XML]")
        String propre = fichier.replaceFirst("(?i)^horaires[_-]?", "")
                               .replaceFirst("(?i)\\.(csv|xml)$", "")
                               .replace('_', ' ')
                               .replace('-', ' ')
                               .trim();
        if (!propre.isEmpty()) {
            propre = propre.substring(0, 1).toUpperCase() + propre.substring(1);
            return propre + suffixeFormat;
        }
        return fichier;
    }

    /**
     * Re-scanne le dossier resources/horaires/ à chaque ouverture de F12 pour détecter
     * immédiatement tout nouveau fichier .csv ou .xml ajouté manuellement, sans redémarrer.
     */
    public void refreshAvailableScheduleFiles() {
        if (csvFilesCombo == null) {
            return;
        }
        String selectionActuelle = (String) csvFilesCombo.getSelectedItem();
        if (selectionActuelle == null || selectionActuelle.isEmpty()) {
            selectionActuelle = configManager.getCityCsv();
        }
        csvFilesCombo.removeAllItems();
        for (String nomFichier : scanAvailableCsvFiles()) {
            csvFilesCombo.addItem(nomFichier);
        }
        csvFilesCombo.setSelectedItem(selectionActuelle);
        refreshSchedulePreviewGrid();
    }

    /**
     * La liste des fichiers d'horaires disponibles (.csv et .xml) dans resources/horaires/.
     */
    private String[] scanAvailableCsvFiles() {
        List<String> fichiers = new ArrayList<>();
        File dossier = new File("resources/horaires");

        for (String[] ville : VILLES) {
            if (new File(dossier, ville[0]).exists()) {
                fichiers.add(ville[0]);
            }
        }

        File[] autres = dossier.listFiles((d, nom) -> {
            String n = nom.toLowerCase();
            return n.endsWith(".csv") || n.endsWith(".xml");
        });
        if (autres != null) {
            for (File f : autres) {
                if (!fichiers.contains(f.getName())) {
                    fichiers.add(f.getName());
                }
            }
        }

        if (fichiers.isEmpty()) {
            fichiers.add("horaires_casablanca.csv");
        }
        return fichiers.toArray(new String[0]);
    }

    // ================= ONGLET 3 : Minuteurs d'Iqama =================
    private JScrollPane buildTab3IqamaTimers() {
        JPanel page = creerPageOnglet();

        // Boutons pour régler les 5 prières d'un coup
        JPanel carteRapide = createCardPanel(I18n.get("iqama.apply.all"));
        carteRapide.setLayout(new FlowLayout(FlowLayout.LEADING, 12, 6));
        for (int minutes : new int[] { 10, 15, 20 }) {
            JButton bouton = createMiniButton(minutes + " " + I18n.get("iqama.min"));
            bouton.addActionListener(e -> setAllIqama(minutes));
            carteRapide.add(bouton);
        }
        page.add(carteRapide);
        page.add(Box.createVerticalStrut(14));

        // Une carte par prière
        JPanel grille = new JPanel(new GridLayout(1, 5, 10, 0));
        grille.setOpaque(false);

        String[] prieres = DailyPrayerTimes.MANDATORY_NAMES;
        iqamaSpinners = new JSpinner[prieres.length];
        for (int i = 0; i < prieres.length; i++) {
            iqamaSpinners[i] = new JSpinner(new SpinnerNumberModel(configManager.getIqamaMinutes(prieres[i]), 1, 60, 1));
            iqamaSpinners[i].setFont(Polices.texte(Font.BOLD, 18));
            grille.add(createPrayerIqamaCard(DailyPrayerTimes.getArabicName(prieres[i]), prieres[i], iqamaSpinners[i]));
        }
        page.add(grille);
        page.add(Box.createVerticalStrut(16));

        // 2ème compteur (après l'Iqama) : durée de l'écran 100 % noir pendant la prière (5 min par défaut)
        JPanel carteDureePriere = createCardPanel(I18n.get("prayer.duration.section"));
        carteDureePriere.setLayout(new BorderLayout(8, 8));

        prayerDurationSpinner = new JSpinner(new SpinnerNumberModel(configManager.getPrayerDurationMinutes(), 1, 60, 1));
        prayerDurationSpinner.setFont(Polices.texte(Font.BOLD, 18));
        prayerDurationSpinner.setPreferredSize(new Dimension(80, 34));

        JPanel ligneReglagePriere = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 4));
        ligneReglagePriere.setOpaque(false);
        ligneReglagePriere.add(new JLabel(I18n.get("prayer.duration.label")));
        ligneReglagePriere.add(prayerDurationSpinner);
        ligneReglagePriere.add(new JLabel(I18n.get("iqama.min")));
        for (int minPreset : new int[] { 3, 5, 7, 10 }) {
            JButton btnMin = createMiniButton(minPreset + " " + I18n.get("iqama.min"));
            btnMin.addActionListener(e -> prayerDurationSpinner.setValue(minPreset));
            ligneReglagePriere.add(btnMin);
        }

        JLabel notePriere = new JLabel("● " + I18n.get("prayer.duration.hint"));
        notePriere.setFont(Polices.texte(Font.PLAIN, 12));
        notePriere.setForeground(Color.DARK_GRAY);

        carteDureePriere.add(ligneReglagePriere, BorderLayout.CENTER);
        carteDureePriere.add(notePriere, BorderLayout.SOUTH);
        page.add(carteDureePriere);

        return new JScrollPane(page);
    }

    private void setAllIqama(int minutes) {
        for (JSpinner spinner : iqamaSpinners) {
            spinner.setValue(minutes);
        }
    }

    /**
     * La carte d'une prière : son nom, un champ pour les minutes et trois boutons rapides.
     */
    private JPanel createPrayerIqamaCard(String arName, String frName, JSpinner spinner) {
        JLabel arLbl = new JLabel(arName, SwingConstants.CENTER);
        arLbl.setAlignmentX(0.5f);
        arLbl.setFont(Polices.arabe(Font.BOLD, 22));
        arLbl.setForeground(COLOR_CRIMSON_DARK);

        JLabel frLbl = new JLabel(frName, SwingConstants.CENTER);
        frLbl.setAlignmentX(0.5f);
        frLbl.setFont(Polices.texte(Font.BOLD, 12));
        frLbl.setForeground(Color.GRAY);

        spinner.setAlignmentX(0.5f);
        spinner.setMaximumSize(new Dimension(85, 34));

        JLabel minLbl = new JLabel(I18n.get("iqama.min"), SwingConstants.CENTER);
        minLbl.setAlignmentX(0.5f);
        minLbl.setFont(Polices.texte(Font.PLAIN, 12));
        minLbl.setForeground(Color.DARK_GRAY);

        JPanel boutonsRapides = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        boutonsRapides.setOpaque(false);
        for (int minutes : new int[] { 10, 15, 20 }) {
            JButton bouton = createMiniButton(String.valueOf(minutes));
            bouton.addActionListener(e -> spinner.setValue(minutes));
            boutonsRapides.add(bouton);
        }

        JPanel carte = new JPanel();
        carte.setLayout(new BoxLayout(carte, BoxLayout.Y_AXIS));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                BorderFactory.createEmptyBorder(12, 10, 12, 10)));
        carte.add(arLbl);
        carte.add(frLbl);
        carte.add(Box.createVerticalStrut(10));
        carte.add(spinner);
        carte.add(Box.createVerticalStrut(4));
        carte.add(minLbl);
        carte.add(Box.createVerticalStrut(8));
        carte.add(boutonsRapides);
        return carte;
    }

    // ================= ONGLET 4 : Microphone & Audio =================
    private JScrollPane buildTab4MicrophoneAndAudio() {
        JPanel page = creerPageOnglet();

        // 1. Écouter l'Adhan pour tester le son
        JPanel carteAdhan = createCardPanel(I18n.get("adhan.section"));
        carteAdhan.setLayout(new BorderLayout(12, 10));

        JLabel info = new JLabel("● " + I18n.get("adhan.file.info"));
        info.setFont(Polices.texte(Font.BOLD, 13));
        info.setForeground(COLOR_CRIMSON_DARK);

        playAdhanPreviewButton = new JButton(I18n.get("adhan.play"));
        playAdhanPreviewButton.setFont(Polices.texte(Font.BOLD, 14));
        playAdhanPreviewButton.setForeground(Color.WHITE);
        playAdhanPreviewButton.setBackground(COLOR_CRIMSON_DARK);
        playAdhanPreviewButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        playAdhanPreviewButton.addActionListener(e -> togglePlayAdhanPreview());

        adhanProgressBar = new JProgressBar(0, 31);
        adhanProgressBar.setPreferredSize(new Dimension(220, 22));
        adhanProgressBar.setForeground(COLOR_GOLD);
        adhanProgressBar.setStringPainted(true);
        adhanProgressBar.setString("00:00 / 00:31");

        JPanel commandesAdhan = new JPanel(new FlowLayout(FlowLayout.LEADING, 12, 8));
        commandesAdhan.setOpaque(false);
        commandesAdhan.add(playAdhanPreviewButton);
        commandesAdhan.add(adhanProgressBar);

        carteAdhan.add(info, BorderLayout.NORTH);
        carteAdhan.add(commandesAdhan, BorderLayout.CENTER);
        page.add(carteAdhan);
        page.add(Box.createVerticalStrut(14));

        // 2. Détection vocale intelligente de l'Iqama au microphone
        JPanel carteVoix = createCardPanel(I18n.get("voice.section"));
        carteVoix.setLayout(new GridBagLayout());

        voiceEnabledCheck = new JCheckBox(I18n.get("voice.enable"), configManager.isVoiceEnabled());
        voiceEnabledCheck.setFont(Polices.texte(Font.BOLD, 14));
        voiceEnabledCheck.setOpaque(false);
        GridBagConstraints ligneCase = creerContraintes();
        ligneCase.gridx = 0;
        ligneCase.gridy = 0;
        ligneCase.gridwidth = 2; // la case à cocher occupe les deux colonnes
        carteVoix.add(voiceEnabledCheck, ligneCase);

        // Choix du périphérique microphone (micro par défaut + micros détectés sur le PC)
        List<String> listeMicros = new ArrayList<>();
        listeMicros.add(I18n.get("voice.device.default"));
        listeMicros.addAll(IqamaVoiceDetector.getAvailableMicrophones());
        micDeviceCombo = new JComboBox<>(listeMicros.toArray(new String[0]));
        micDeviceCombo.setFont(Polices.texte(Font.PLAIN, 13));
        String microSauvegarde = configManager.getVoiceDevice();
        if (!microSauvegarde.isEmpty() && listeMicros.contains(microSauvegarde)) {
            micDeviceCombo.setSelectedItem(microSauvegarde);
        } else {
            micDeviceCombo.setSelectedIndex(0);
        }
        micDeviceCombo.addActionListener(e -> {
            if (testVoiceDetector != null && testVoiceDetector.isListening()) {
                stopMicTest();
                startMicTest();
            }
        });

        // Délai de garde après l'Adhan (en secondes, 10 s par défaut) + boutons rapides
        guardDelaySpinner = new JSpinner(new SpinnerNumberModel(configManager.getVoiceGuardSeconds(), 0, 600, 1));
        guardDelaySpinner.setFont(Polices.texte(Font.BOLD, 14));
        guardDelaySpinner.setPreferredSize(new Dimension(75, 30));

        JPanel ligneDelaiGarde = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        ligneDelaiGarde.setOpaque(false);
        ligneDelaiGarde.add(guardDelaySpinner);
        ligneDelaiGarde.add(new JLabel(I18n.get("voice.guard.hint")));
        for (int sec : new int[] { 0, 10, 30, 60 }) {
            JButton btnSec = createMiniButton(sec + "s");
            btnSec.addActionListener(e -> guardDelaySpinner.setValue(sec));
            ligneDelaiGarde.add(btnSec);
        }

        // Curseur de sensibilité minimale (le "seuil" RMS) avec sa valeur à droite
        int seuil = configManager.getVoiceThreshold();
        thresholdSlider = new JSlider(500, 10000, seuil);
        thresholdSlider.setMajorTickSpacing(2000);
        thresholdSlider.setMinorTickSpacing(500);
        thresholdSlider.setPaintTicks(true);
        thresholdSlider.setPaintLabels(true);
        thresholdSlider.setOpaque(false);

        JLabel valeurSeuil = new JLabel(String.valueOf(seuil));
        valeurSeuil.setFont(Polices.texte(Font.BOLD, 14));
        thresholdSlider.addChangeListener(e -> {
            int val = thresholdSlider.getValue();
            valeurSeuil.setText(String.valueOf(val));
            if (testVoiceDetector != null) {
                testVoiceDetector.setThreshold(val);
            }
        });

        JPanel ligneCurseur = new JPanel(new BorderLayout(10, 0));
        ligneCurseur.setOpaque(false);
        ligneCurseur.add(thresholdSlider, BorderLayout.CENTER);
        ligneCurseur.add(valeurSeuil, BorderLayout.LINE_END);

        // Vumètre 1 : niveau vocal filtré (300 - 3400 Hz) et reconnaissance Voix vs Bruit
        micLiveProgressBar = new JProgressBar(0, 10000);
        micLiveProgressBar.setStringPainted(true);
        micLiveProgressBar.setString(I18n.get("mic.inactive"));
        micLiveProgressBar.setPreferredSize(new Dimension(300, 26));
        micLiveProgressBar.setForeground(new Color(40, 167, 69));

        // Vumètre 2 : progression de la confirmation Iqama (0-100 %) + bruit ambiant et seuil dynamique
        micConfirmProgressBar = new JProgressBar(0, 100);
        micConfirmProgressBar.setStringPainted(true);
        micConfirmProgressBar.setString(String.format(I18n.get("mic.ambient.info"), 0, 0, seuil));
        micConfirmProgressBar.setPreferredSize(new Dimension(300, 24));
        micConfirmProgressBar.setForeground(COLOR_GOLD);

        ajouterLigne(carteVoix, 1, I18n.get("voice.device"), micDeviceCombo, 0.35);
        ajouterLigne(carteVoix, 2, I18n.get("voice.guard"), ligneDelaiGarde, 0.35);
        ajouterLigne(carteVoix, 3, I18n.get("voice.threshold"), ligneCurseur, 0.35);
        ajouterLigne(carteVoix, 4, I18n.get("voice.live"), micLiveProgressBar, 0.35);
        ajouterLigne(carteVoix, 5, I18n.get("voice.confirm.label"), micConfirmProgressBar, 0.35);

        micTestButton = new JButton(I18n.get("btn.mic.test"));
        micTestButton.setFont(Polices.texte(Font.BOLD, 13));
        micTestButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        micTestButton.addActionListener(e -> toggleMicTest());

        // Petit bouton discret ("presque caché") pour déplier les réglages avancés
        JButton btnOptionsAvancees = new JButton(I18n.get("voice.advanced.show"));
        btnOptionsAvancees.setFont(Polices.texte(Font.PLAIN, 11));
        btnOptionsAvancees.setForeground(new Color(140, 145, 152));
        btnOptionsAvancees.setContentAreaFilled(false);
        btnOptionsAvancees.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        btnOptionsAvancees.setFocusPainted(false);
        btnOptionsAvancees.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel barreBoutonTest = new JPanel(new BorderLayout(10, 0));
        barreBoutonTest.setOpaque(false);
        barreBoutonTest.add(micTestButton, BorderLayout.LINE_START);
        barreBoutonTest.add(btnOptionsAvancees, BorderLayout.LINE_END);

        GridBagConstraints ligneBouton = creerContraintes();
        ligneBouton.gridx = 1;
        ligneBouton.gridy = 6;
        carteVoix.add(barreBoutonTest, ligneBouton);

        // Panneau avancé replié par défaut (tolérance de pause de 2,5 s entre les phrases de l'Iqama)
        double pauseInitialeSec = configManager.getVoicePauseMs() / 1000.0;
        pauseHoldSpinner = new JSpinner(new SpinnerNumberModel(pauseInitialeSec, 0.0, 10.0, 0.5));
        pauseHoldSpinner.setFont(Polices.texte(Font.BOLD, 13));
        pauseHoldSpinner.setPreferredSize(new Dimension(70, 28));
        pauseHoldSpinner.addChangeListener(e -> {
            if (testVoiceDetector != null) {
                testVoiceDetector.setPauseHoldMillis(getSelectedPauseHoldMillis());
            }
        });

        JPanel panneauAvance = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        panneauAvance.setBackground(new Color(248, 249, 251));
        panneauAvance.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(228, 231, 236), 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        panneauAvance.add(new JLabel(I18n.get("voice.pause.label")));
        panneauAvance.add(pauseHoldSpinner);
        panneauAvance.add(new JLabel(I18n.get("voice.pause.hint")));
        for (double valSec : new double[] { 1.5, 2.5, 4.0 }) {
            JButton btnPreset = createMiniButton(valSec + "s");
            btnPreset.addActionListener(e -> pauseHoldSpinner.setValue(valSec));
            panneauAvance.add(btnPreset);
        }
        panneauAvance.setVisible(false); // caché par défaut

        btnOptionsAvancees.addActionListener(e -> {
            boolean afficher = !panneauAvance.isVisible();
            panneauAvance.setVisible(afficher);
            btnOptionsAvancees.setText(I18n.get(afficher ? "voice.advanced.hide" : "voice.advanced.show"));
            carteVoix.revalidate();
            carteVoix.repaint();
        });

        GridBagConstraints ligneAvancee = creerContraintes();
        ligneAvancee.gridx = 0;
        ligneAvancee.gridy = 7;
        ligneAvancee.gridwidth = 2;
        carteVoix.add(panneauAvance, ligneAvancee);

        page.add(carteVoix);
        return new JScrollPane(page);
    }

    // ---------- Test de l'Adhan ----------

    private void togglePlayAdhanPreview() {
        if (previewAudioPlayer != null && previewAudioPlayer.isPlaying()) {
            stopAdhanPreview();
        } else {
            startAdhanPreview();
        }
    }

    private void startAdhanPreview() {
        if (previewAudioPlayer == null) {
            previewAudioPlayer = new AdhanAudioPlayer();
        }

        playAdhanPreviewButton.setText(I18n.get("adhan.stop"));
        playAdhanPreviewButton.setBackground(new Color(200, 35, 51));

        // À la fin de l'Adhan, on remet le bouton à son état normal
        previewAudioPlayer.playAdhan(() -> stopAdhanPreview());

        // Toutes les 250 ms, on fait avancer la barre de progression
        if (adhanProgressTimer != null) {
            adhanProgressTimer.stop();
        }
        adhanProgressTimer = new Timer(250, e -> {
            if (previewAudioPlayer.isPlaying()) {
                long position = previewAudioPlayer.getMicrosecondPosition() / 1_000_000L; // en secondes
                long duree = Math.max(1, previewAudioPlayer.getMicrosecondLength() / 1_000_000L);
                adhanProgressBar.setMaximum((int) duree);
                adhanProgressBar.setValue((int) position);
                adhanProgressBar.setString(String.format("%02d:%02d / %02d:%02d",
                        position / 60, position % 60, duree / 60, duree % 60));
            } else {
                stopAdhanPreview();
            }
        });
        adhanProgressTimer.start();
    }

    private void stopAdhanPreview() {
        if (previewAudioPlayer != null) {
            previewAudioPlayer.stop();
        }
        if (adhanProgressTimer != null) {
            adhanProgressTimer.stop();
        }
        playAdhanPreviewButton.setText(I18n.get("adhan.play"));
        playAdhanPreviewButton.setBackground(COLOR_CRIMSON_DARK);
        adhanProgressBar.setValue(0);
        adhanProgressBar.setString("00:00 / 00:31");
    }

    // ---------- Test du microphone ----------

    private void toggleMicTest() {
        if (testVoiceDetector != null && testVoiceDetector.isListening()) {
            stopMicTest();
        } else {
            startMicTest();
        }
    }

    private String getSelectedMicDeviceName() {
        if (micDeviceCombo == null || micDeviceCombo.getSelectedIndex() <= 0) {
            return "";
        }
        Object selection = micDeviceCombo.getSelectedItem();
        return (selection != null) ? selection.toString() : "";
    }

    private int getSelectedPauseHoldMillis() {
        if (pauseHoldSpinner == null) {
            return 2500;
        }
        double secondes = ((Number) pauseHoldSpinner.getValue()).doubleValue();
        return (int) Math.round(secondes * 1000.0);
    }

    private void startMicTest() {
        if (testVoiceDetector == null) {
            testVoiceDetector = new IqamaVoiceDetector();
        }
        testVoiceDetector.setThreshold(thresholdSlider.getValue());
        testVoiceDetector.setPauseHoldMillis(getSelectedPauseHoldMillis());
        testVoiceDetector.setPreferredMixerName(getSelectedMicDeviceName());
        testVoiceDetector.startListening(null); // null : mode test continu (ne se coupe pas à 100 %)

        micTestButton.setText(I18n.get("btn.mic.stop"));

        // Toutes les 100 ms, on lit l'analyse vocale et on met les deux barres à jour
        if (micLevelTimer != null) {
            micLevelTimer.stop();
        }
        micLevelTimer = new Timer(100, e -> {
            if (!testVoiceDetector.isListening()) {
                stopMicTest(); // le micro est indisponible
                return;
            }
            int niveauVocal = testVoiceDetector.getLastRms();
            int confirmation = testVoiceDetector.getConfirmationPercent();
            int bruitAmbiant = testVoiceDetector.getAmbientRms();
            int seuilDynamique = testVoiceDetector.getEffectiveThreshold();
            IqamaVoiceDetector.SignalState etat = testVoiceDetector.getDisplaySignalState();

            micLiveProgressBar.setValue(niveauVocal);
            if (etat == IqamaVoiceDetector.SignalState.VOICE_DETECTED) {
                micLiveProgressBar.setString(I18n.get("mic.active") + niveauVocal + I18n.get("mic.exceeded"));
                micLiveProgressBar.setForeground(new Color(25, 135, 84));
            } else if (etat == IqamaVoiceDetector.SignalState.NOISE_IGNORED) {
                micLiveProgressBar.setString(I18n.get("mic.active") + niveauVocal + I18n.get("mic.noise.ignored"));
                micLiveProgressBar.setForeground(new Color(230, 126, 34));
            } else {
                micLiveProgressBar.setString(I18n.get("mic.active") + niveauVocal);
                micLiveProgressBar.setForeground(new Color(40, 167, 69));
            }

            micConfirmProgressBar.setValue(confirmation);
            micConfirmProgressBar.setString(String.format(
                    I18n.get("mic.ambient.info"), confirmation, bruitAmbiant, seuilDynamique));
            micConfirmProgressBar.setForeground(confirmation >= 100 ? COLOR_GREEN : COLOR_GOLD);
        });
        micLevelTimer.start();
    }

    private void stopMicTest() {
        if (micLevelTimer != null) {
            micLevelTimer.stop();
            micLevelTimer = null;
        }
        if (testVoiceDetector != null) {
            testVoiceDetector.stopListening();
        }
        micTestButton.setText(I18n.get("btn.mic.test"));
        micLiveProgressBar.setValue(0);
        micLiveProgressBar.setString(I18n.get("mic.inactive"));
        if (micConfirmProgressBar != null) {
            micConfirmProgressBar.setValue(0);
            micConfirmProgressBar.setString(String.format(
                    I18n.get("mic.ambient.info"), 0, 0, thresholdSlider.getValue()));
        }
    }

    /**
     * Coupe tous les sons de la fenêtre (Adhan de test et micro de test).
     */
    private void stopAllAudio() {
        if (micLevelTimer != null) {
            stopMicTest();
        }
        if (previewAudioPlayer != null) {
            previewAudioPlayer.stop();
        }
        if (adhanProgressTimer != null) {
            adhanProgressTimer.stop();
        }
    }

    // ================= Barre du bas : boutons =================
    private JPanel buildBottomButtonsPanel() {
        // Simuler un Adhan complet pour tester l'installation
        JButton simButton = new JButton(I18n.get("btn.simulate"));
        simButton.setToolTipText(I18n.get("btn.simulate.tip"));
        simButton.setFont(Polices.texte(Font.BOLD, 13));
        simButton.setForeground(COLOR_CRIMSON_DARK);
        simButton.setBackground(new Color(254, 243, 244));
        simButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_CRIMSON_DARK, 1, true),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)));
        simButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        simButton.addActionListener(e -> {
            if (prayerStateController != null) {
                stopAllAudio();
                // Appliquer immédiatement en mémoire les réglages d'Iqama, de durée de prière et de micro pour la simulation
                for (int i = 0; i < iqamaSpinners.length; i++) {
                    configManager.setIqamaMinutes(DailyPrayerTimes.MANDATORY_NAMES[i], (Integer) iqamaSpinners[i].getValue());
                }
                if (prayerDurationSpinner != null) {
                    configManager.setPrayerDurationMinutes((Integer) prayerDurationSpinner.getValue());
                }
                configManager.setVoiceEnabled(voiceEnabledCheck.isSelected());
                configManager.setVoiceThreshold(thresholdSlider.getValue());
                configManager.setVoiceGuardSeconds((Integer) guardDelaySpinner.getValue());
                configManager.setVoicePauseMs(getSelectedPauseHoldMillis());
                configManager.setVoiceDevice(getSelectedMicDeviceName());
                setVisible(false);
                prayerStateController.startAdhanSequence("dohr");
            }
        });

        JButton defaultsButton = new JButton(I18n.get("btn.defaults"));
        defaultsButton.setFont(Polices.texte(Font.PLAIN, 13));
        defaultsButton.addActionListener(e -> resetToDefaults());

        JPanel boutonsGauche = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        boutonsGauche.setOpaque(false);
        boutonsGauche.add(simButton);
        boutonsGauche.add(defaultsButton);

        // Annuler et Enregistrer
        JButton cancelButton = new JButton(I18n.get("btn.cancel"));
        cancelButton.setFont(Polices.texte(Font.PLAIN, 13));
        cancelButton.addActionListener(e -> {
            stopAllAudio();
            dispose();
        });

        JButton saveButton = new JButton("✓ " + I18n.get("btn.save"));
        saveButton.setFont(Polices.texte(Font.BOLD, 14));
        saveButton.setBackground(COLOR_GREEN);
        saveButton.setForeground(Color.WHITE);
        saveButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(25, 110, 25), 1, true),
                BorderFactory.createEmptyBorder(7, 18, 7, 18)));
        saveButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        saveButton.addActionListener(e -> saveAndApply());

        JPanel boutonsDroite = new JPanel(new FlowLayout(FlowLayout.TRAILING, 10, 0));
        boutonsDroite.setOpaque(false);
        boutonsDroite.add(cancelButton);
        boutonsDroite.add(saveButton);

        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER),
                new EmptyBorder(12, 16, 14, 16)));
        panel.setBackground(Color.WHITE);
        panel.add(boutonsGauche, BorderLayout.LINE_START);
        panel.add(boutonsDroite, BorderLayout.LINE_END);
        return panel;
    }

    private void resetToDefaults() {
        int reponse = JOptionPane.showConfirmDialog(this,
                I18n.get("msg.reset.confirm"), I18n.get("msg.reset.title"), JOptionPane.YES_NO_OPTION);
        if (reponse == JOptionPane.YES_OPTION) {
            configManager.initDefaults();
            configManager.save();
            scheduleLoader.loadFromFile(new File("resources/horaires", configManager.getCityCsv()));
            timeCheckService.refreshTodayTimes();
            mainFrame.reloadUI();
            buildUI();
        }
    }

    /**
     * Copie les valeurs de tous les champs dans le ConfigManager, enregistre, et met l'écran à jour.
     */
    private void saveAndApply() {
        stopAllAudio();

        // Langue
        configManager.setAppLanguage(langComboBox.getSelectedIndex() == 0 ? I18n.LANG_AR : I18n.LANG_FR);

        // Onglet 1 : mosquée, versets coraniques, durée de rotation et annonces/invocations
        configManager.setMosqueName(mosqueNameField.getText().trim());
        configManager.setQuranVerse(quranVerseArea.getText().trim());
        if (rotationSecondsSpinner != null) {
            configManager.setRotationSeconds((Integer) rotationSecondsSpinner.getValue());
        }
        configManager.setWeatherTemp(weatherTempField.getText().trim());
        configManager.setWeatherMinMax(weatherMinMaxField.getText().trim());
        configManager.setAnnouncementText(announcementArea.getText().trim());

        // Onglet 2 : ville, décalages manuels des 6 horaires, calendrier et horloge
        String csvChoisi = (String) csvFilesCombo.getSelectedItem();
        if (csvChoisi != null && !csvChoisi.equals(configManager.getCityCsv())) {
            configManager.setCityCsv(csvChoisi);
            scheduleLoader.loadFromFile(new File("resources/horaires", csvChoisi));
        }
        if (prayerOffsetSpinners != null) {
            for (int i = 0; i < HORAIRES_AFFICHES.length; i++) {
                configManager.setPrayerOffsetMinutes(HORAIRES_AFFICHES[i][0], (Integer) prayerOffsetSpinners[i].getValue());
            }
        }
        timeCheckService.refreshTodayTimes();

        configManager.setHijriAdjustment((Integer) hijriSpinner.getValue());
        configManager.setDuhaOffset((Integer) duhaOffsetSpinner.getValue());
        configManager.setClock24h(clock24Radio.isSelected());

        // Onglet 3 : minuteurs d'Iqama et durée de l'écran noir de prière
        for (int i = 0; i < iqamaSpinners.length; i++) {
            configManager.setIqamaMinutes(DailyPrayerTimes.MANDATORY_NAMES[i], (Integer) iqamaSpinners[i].getValue());
        }
        if (prayerDurationSpinner != null) {
            configManager.setPrayerDurationMinutes((Integer) prayerDurationSpinner.getValue());
        }

        // Onglet 4 : microphone
        configManager.setVoiceEnabled(voiceEnabledCheck.isSelected());
        configManager.setVoiceThreshold(thresholdSlider.getValue());
        configManager.setVoiceGuardSeconds((Integer) guardDelaySpinner.getValue());
        configManager.setVoicePauseMs(getSelectedPauseHoldMillis());
        configManager.setVoiceDevice(getSelectedMicDeviceName());

        // Enregistrement dans le fichier + rafraîchissement du tableau de bord
        configManager.save();
        mainFrame.reloadUI();

        JOptionPane.showMessageDialog(this,
                I18n.get("msg.saved.body"), I18n.get("msg.saved.title"), JOptionPane.INFORMATION_MESSAGE);
        dispose();
    }

    // ================= Outils pour construire l'interface =================

    /**
     * Une page d'onglet vide : une colonne où on empile des cartes.
     */
    private JPanel creerPageOnglet() {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBorder(new EmptyBorder(16, 20, 16, 20));
        page.setBackground(COLOR_BG_LIGHT);
        return page;
    }

    /**
     * Une carte : un rectangle blanc avec un titre. On choisit son layout après l'avoir créée.
     */
    private JPanel createCardPanel(String title) {
        JPanel carte = new JPanel();
        carte.setBackground(Color.WHITE);
        Border contour = BorderFactory.createLineBorder(COLOR_BORDER, 1, true);
        TitledBorder bordureTitre = BorderFactory.createTitledBorder(contour, " " + title + " ");
        bordureTitre.setTitleFont(Polices.texte(Font.BOLD, 13));
        bordureTitre.setTitleColor(COLOR_CRIMSON_DARK);
        carte.setBorder(BorderFactory.createCompoundBorder(bordureTitre, new EmptyBorder(10, 14, 10, 14)));
        return carte;
    }

    private JButton createMiniButton(String text) {
        JButton bouton = new JButton(text);
        bouton.setFont(Polices.texte(Font.PLAIN, 12));
        bouton.setBackground(new Color(245, 246, 248));
        bouton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)));
        bouton.setFocusPainted(false);
        bouton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return bouton;
    }

    /**
     * Les réglages de base d'une cellule de GridBagLayout (marges, étirement horizontal).
     */
    private GridBagConstraints creerContraintes() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        return c;
    }

    /**
     * Ajoute une ligne "texte | composant" dans une carte qui utilise un GridBagLayout.
     * @param poidsTexte la part de largeur prise par le texte (0.25 = un quart, le reste va au composant)
     */
    private void ajouterLigne(JPanel carte, int ligne, String texte, JComponent composant, double poidsTexte) {
        GridBagConstraints c = creerContraintes();
        c.gridy = ligne;

        c.gridx = 0;
        c.weightx = poidsTexte;
        carte.add(new JLabel(texte), c);

        c.gridx = 1;
        c.weightx = 1 - poidsTexte;
        carte.add(composant, c);
    }
}
