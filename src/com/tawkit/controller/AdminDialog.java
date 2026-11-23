package com.tawkit.controller;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.MainFrame;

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
import java.time.LocalTime;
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
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

/**
 * نافذة الإدارة والتحكم الشاملة والمطورة لنظام توقيت المسجد.
 * Interface d'administration moderne, intuitive et bilingue (Arabe / Français).
 * Géré par le Membre 3.
 */
public class AdminDialog extends JDialog {

    private final MainFrame mainFrame;
    private final ConfigManager configManager;
    private final CsvScheduleLoader scheduleLoader;
    private final TimeCheckService timeCheckService;
    private final PrayerStateController prayerStateController;

    // Palette de style
    private static final Color COLOR_CRIMSON_DARK = new Color(75, 8, 16);
    private static final Color COLOR_CRIMSON_DEEP = new Color(45, 4, 9);
    private static final Color COLOR_GOLD = new Color(212, 175, 55);
    private static final Color COLOR_AMBER = new Color(255, 205, 90);
    private static final Color COLOR_BG_LIGHT = new Color(248, 249, 250);
    private static final Color COLOR_BORDER = new Color(220, 224, 230);
    private static final Color COLOR_GREEN = new Color(34, 139, 34);

    // Sélecteur de langue
    private JComboBox<String> langComboBox;

    // Onglets & Conteneurs
    private JTabbedPane tabbedPane;

    // Onglet 1 : Mosquée & Annonces
    private JTextField mosqueNameField;
    private JLabel mosquePreviewLabel;
    private JComboBox<String> quranVersePresetCombo;
    private JTextField quranVerseField;
    private JLabel quranPreviewLabel;
    private JTextField weatherTempField;
    private JTextField weatherMinMaxField;
    private JTextArea announcementArea;

    // Onglet 2 : Horaires & Calendrier
    private JComboBox<String> csvFilesCombo;
    private JPanel todayScheduleGrid;
    private JSpinner hijriSpinner;
    private JSpinner duhaOffsetSpinner;
    private JLabel duhaPreviewLabel;
    private JRadioButton clock24Radio;
    private JRadioButton clock12Radio;

    // Onglet 3 : Minuteurs d'Iqama
    private JSpinner fajrSpinner;
    private JSpinner dohrSpinner;
    private JSpinner asrSpinner;
    private JSpinner maghribSpinner;
    private JSpinner ichaSpinner;

    // Onglet 4 : Microphone & Audio
    private AdhanAudioPlayer previewAudioPlayer;
    private JButton playAdhanPreviewButton;
    private JProgressBar adhanProgressBar;
    private JLabel adhanTimerLabel;
    private Timer adhanProgressTimer;

    private JCheckBox voiceEnabledCheck;
    private JSlider thresholdSlider;
    private JLabel thresholdValueLabel;
    private JProgressBar micLiveProgressBar;
    private JButton micTestButton;
    private boolean isTestingMic = false;
    private IqamaVoiceDetector testVoiceDetector;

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

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                stopAllAudio();
            }
        });
    }

    private void stopAllAudio() {
        stopMicTest();
        if (previewAudioPlayer != null) {
            previewAudioPlayer.stop();
        }
        if (adhanProgressTimer != null) {
            adhanProgressTimer.stop();
        }
    }

    private void buildUI() {
        stopAllAudio();
        getContentPane().removeAll();

        // 1. En-tête Impérial avec identité visuelle et sélecteur de langue
        add(buildHeaderBanner(), BorderLayout.NORTH);

        // 2. Onglets de configuration stylisés
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tabbedPane.setBackground(Color.WHITE);

        tabbedPane.addTab(I18n.get("tab.mosque"), buildTab1MosqueAndAnnouncements());
        tabbedPane.addTab(I18n.get("tab.schedule"), buildTab2ScheduleAndCalendar());
        tabbedPane.addTab(I18n.get("tab.iqama"), buildTab3IqamaTimers());
        tabbedPane.addTab(I18n.get("tab.audio"), buildTab4MicrophoneAndAudio());

        add(tabbedPane, BorderLayout.CENTER);

        // 3. Barre inférieure d'actions
        add(buildBottomButtonsPanel(), BorderLayout.SOUTH);

        // Application de l'orientation RTL ou LTR
        applyOrientation(I18n.isArabic() ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT);

        setTitle(I18n.get("admin.title"));
        revalidate();
        repaint();
    }

    private void applyOrientation(ComponentOrientation orientation) {
        applyComponentOrientation(orientation);
    }

    // ================= EN-TÊTE SUPÉRIEUR IMPÉRIAL =================
    private JPanel buildHeaderBanner() {
        JPanel header = new JPanel(new BorderLayout(15, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, COLOR_CRIMSON_DARK, getWidth(), getHeight(), COLOR_CRIMSON_DEEP);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());

                // Liseré or inférieur
                g2.setColor(COLOR_GOLD);
                g2.fillRect(0, getHeight() - 2, getWidth(), 2);
                g2.dispose();
            }
        };
        header.setBorder(new EmptyBorder(14, 22, 14, 22));

        // Bloc Titre & Sous-titre
        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel mainTitle = new JLabel("🕌 " + I18n.get("admin.title"));
        mainTitle.setFont(new Font("Traditional Arabic", Font.BOLD, 22));
        if (mainTitle.getFont().getName().equalsIgnoreCase("Dialog")) {
            mainTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        }
        mainTitle.setForeground(COLOR_AMBER);

        String moroccoSubtitle = I18n.isFrench()
                ? "Royaume du Maroc • Ministère des Habous et des Affaires Islamiques"
                : "المملكة المغربية  •  وزارة الأوقاف والشؤون الإسلامية";
        JLabel subTitle = new JLabel(moroccoSubtitle + "  —  " + I18n.get("admin.subtitle"));
        subTitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subTitle.setForeground(new Color(235, 220, 195));

        titleBox.add(mainTitle);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subTitle);

        // Bloc Sélecteur de langue & Statut
        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.TRAILING, 12, 6));
        rightBox.setOpaque(false);

        JLabel langLabel = new JLabel(I18n.get("lang.label"));
        langLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        langLabel.setForeground(Color.WHITE);

        String[] langs = { "العربية (Arabic)", "Français (French)" };
        langComboBox = new JComboBox<>(langs);
        langComboBox.setSelectedIndex(I18n.isArabic() ? 0 : 1);
        langComboBox.setFont(new Font("Segoe UI", Font.BOLD, 13));
        langComboBox.setBackground(Color.WHITE);
        langComboBox.setFocusable(false);
        langComboBox.addActionListener(e -> onLanguageChanged());

        rightBox.add(langLabel);
        rightBox.add(langComboBox);

        header.add(titleBox, BorderLayout.LINE_START);
        header.add(rightBox, BorderLayout.LINE_END);
        return header;
    }

    private void onLanguageChanged() {
        String selectedLang = (langComboBox.getSelectedIndex() == 0) ? I18n.LANG_AR : I18n.LANG_FR;
        if (!selectedLang.equalsIgnoreCase(I18n.getCurrentLang())) {
            I18n.setLanguage(selectedLang);
            configManager.setAppLanguage(selectedLang);
            buildUI();
        }
    }

    // ================= ONGLET 1 : Mosquée & Annonces =================
    private JScrollPane buildTab1MosqueAndAnnouncements() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(16, 20, 16, 20));
        content.setBackground(COLOR_BG_LIGHT);

        // 1. Identité du مسجد
        JPanel cardMosque = createCardPanel(I18n.get("mosque.identity"));
        cardMosque.setLayout(new GridBagLayout());
        GridBagConstraints gbc = createGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.25;
        cardMosque.add(new JLabel(I18n.get("mosque.name")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.75;
        mosqueNameField = new JTextField(configManager.getMosqueName(), 25);
        mosqueNameField.setFont(new Font("Traditional Arabic", Font.BOLD, 20));
        mosqueNameField.setForeground(new Color(60, 10, 15));
        cardMosque.add(mosqueNameField, gbc);

        // Aperçu en direct du nom du مسجد
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.25;
        cardMosque.add(new JLabel(I18n.get("mosque.preview")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.75;
        mosquePreviewLabel = new JLabel(configManager.getMosqueName(), SwingConstants.CENTER);
        mosquePreviewLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 24));
        mosquePreviewLabel.setForeground(COLOR_GOLD);
        mosquePreviewLabel.setOpaque(true);
        mosquePreviewLabel.setBackground(new Color(55, 6, 12));
        mosquePreviewLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_GOLD, 1, true),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));
        mosqueNameField.addCaretListener(e -> mosquePreviewLabel.setText(mosqueNameField.getText().trim()));
        cardMosque.add(mosquePreviewLabel, gbc);

        content.add(cardMosque);
        content.add(Box.createVerticalStrut(14));

        // 2. Verset Coranique
        JPanel cardQuran = createCardPanel(I18n.get("quran.section"));
        cardQuran.setLayout(new GridBagLayout());
        gbc = createGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.25;
        cardQuran.add(new JLabel(I18n.get("quran.presets")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.75;
        String[] quranPresets = {
                "﴿ وَمَن يُؤْمِن بِٱللَّهِ يَهْدِ قَلْبَهُۥ ﴾",
                "﴿ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ ﴾",
                "﴿ وَأَقِمِ ٱلصَّلَوٰةَ إِنَّ ٱلصَّلَوٰةَ تَنْهَىٰ عَنِ ٱلْفَحْشَآءِ وَٱلْمُنكَرِ ﴾",
                "﴿ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ ﴾",
                "﴿ إِنَّ ٱلصَّلَوٰةَ كَانَتْ عَلَى ٱلْمُؤْمِنِينَ كِتَٰبًا مَّوْقُوتًا ﴾"
        };
        quranVersePresetCombo = new JComboBox<>(quranPresets);
        quranVersePresetCombo.setFont(new Font("Traditional Arabic", Font.BOLD, 17));
        quranVersePresetCombo.setSelectedItem(configManager.getQuranVerse());
        cardQuran.add(quranVersePresetCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.25;
        cardQuran.add(new JLabel(I18n.get("quran.verse")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.75;
        quranVerseField = new JTextField(configManager.getQuranVerse(), 25);
        quranVerseField.setFont(new Font("Traditional Arabic", Font.BOLD, 19));
        quranVersePresetCombo.addActionListener(e -> {
            String sel = (String) quranVersePresetCombo.getSelectedItem();
            if (sel != null) quranVerseField.setText(sel);
        });
        cardQuran.add(quranVerseField, gbc);

        // Aperçu en direct de la calligraphie
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.25;
        cardQuran.add(new JLabel(I18n.get("quran.preview")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.75;
        quranPreviewLabel = new JLabel(configManager.getQuranVerse(), SwingConstants.CENTER);
        quranPreviewLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 22));
        quranPreviewLabel.setForeground(COLOR_AMBER);
        quranPreviewLabel.setOpaque(true);
        quranPreviewLabel.setBackground(new Color(40, 5, 10));
        quranPreviewLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(212, 175, 55, 120), 1, true),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));
        quranVerseField.addCaretListener(e -> quranPreviewLabel.setText(quranVerseField.getText().trim()));
        cardQuran.add(quranPreviewLabel, gbc);

        content.add(cardQuran);
        content.add(Box.createVerticalStrut(14));

        // 3. Météo & Hadiths
        JPanel cardMisc = createCardPanel(I18n.get("weather.title"));
        cardMisc.setLayout(new GridBagLayout());
        gbc = createGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.25;
        cardMisc.add(new JLabel(I18n.get("weather.current")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.75;
        JPanel weatherRow = new JPanel(new FlowLayout(FlowLayout.LEADING, 12, 0));
        weatherRow.setOpaque(false);
        weatherTempField = new JTextField(configManager.getWeatherTemp(), 6);
        weatherTempField.setFont(new Font("Segoe UI", Font.BOLD, 15));
        weatherMinMaxField = new JTextField(configManager.getWeatherMinMax(), 8);
        weatherMinMaxField.setFont(new Font("Segoe UI", Font.BOLD, 15));
        weatherRow.add(weatherTempField);
        weatherRow.add(new JLabel(I18n.get("weather.minmax")));
        weatherRow.add(weatherMinMaxField);
        cardMisc.add(weatherRow, gbc);

        content.add(cardMisc);
        content.add(Box.createVerticalStrut(14));

        // 4. Bandeau d'annonces
        JPanel cardAnnounce = createCardPanel(I18n.get("announcements.section"));
        cardAnnounce.setLayout(new BorderLayout(8, 8));

        JPanel quickBar = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 4));
        quickBar.setOpaque(false);
        quickBar.add(new JLabel(I18n.get("announcements.quick")));

        JButton btnHizb = createMiniButton(I18n.get("announcements.hizb"));
        btnHizb.addActionListener(e -> appendAnnouncement("قراءة الحزب الراتب جماعة بعد صلاتي الصبح والمغرب (سنة مساجد المملكة المغربية)"));
        JButton btnJumuaa = createMiniButton(I18n.get("announcements.jumuaa"));
        btnJumuaa.addActionListener(e -> appendAnnouncement("خطبة وصلاة الجمعة تبدأ على الساعة 13:00 برحاب المسجد"));
        JButton btnLesson = createMiniButton(I18n.get("announcements.lesson"));
        btnLesson.addActionListener(e -> appendAnnouncement("درس في الفقه والحديث الشريف وفق المذهب المالكي بعد صلاة المغرب"));
        JButton btnJanaza = createMiniButton(I18n.get("announcements.janaza"));
        btnJanaza.addActionListener(e -> appendAnnouncement("صلاة الجنازة بعد صلاة الظهر مباشرة"));
        JButton btnDon = createMiniButton(I18n.get("announcements.donation"));
        btnDon.addActionListener(e -> appendAnnouncement("حملة تبرعات لصالح صيانة مرافق المسجد"));

        quickBar.add(btnHizb);
        quickBar.add(btnJumuaa);
        quickBar.add(btnLesson);
        quickBar.add(btnJanaza);
        quickBar.add(btnDon);

        announcementArea = new JTextArea(configManager.getAnnouncementText(), 3, 25);
        announcementArea.setFont(new Font("Traditional Arabic", Font.PLAIN, 17));
        announcementArea.setLineWrap(true);
        announcementArea.setWrapStyleWord(true);
        announcementArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        cardAnnounce.add(quickBar, BorderLayout.NORTH);
        cardAnnounce.add(new JScrollPane(announcementArea), BorderLayout.CENTER);
        content.add(cardAnnounce);

        return new JScrollPane(content);
    }

    private void appendAnnouncement(String text) {
        String cur = announcementArea.getText().trim();
        if (cur.isEmpty()) {
            announcementArea.setText(text);
        } else {
            announcementArea.setText(cur + "  |  " + text);
        }
    }

    // ================= ONGLET 2 : Horaires & Calendrier =================
    private JScrollPane buildTab2ScheduleAndCalendar() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(16, 20, 16, 20));
        content.setBackground(COLOR_BG_LIGHT);

        // 1. Fichier CSV & Tableau des Horaires du jour
        JPanel cardCsv = createCardPanel(I18n.get("schedule.section"));
        cardCsv.setLayout(new BorderLayout(10, 10));

        JPanel topCsv = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        topCsv.setOpaque(false);
        topCsv.add(new JLabel(I18n.get("city.csv")));
        csvFilesCombo = new JComboBox<>(scanAvailableCsvFiles());
        csvFilesCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof String fn) {
                    lbl.setText(getMoroccanCityLabel(fn));
                }
                return lbl;
            }
        });
        csvFilesCombo.setSelectedItem(configManager.getCityCsv());
        csvFilesCombo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        csvFilesCombo.addActionListener(e -> refreshSchedulePreviewGrid());
        topCsv.add(csvFilesCombo);

        cardCsv.add(topCsv, BorderLayout.NORTH);

        // Grille de prévisualisation des horaires d'aujourd'hui
        todayScheduleGrid = new JPanel(new GridLayout(1, 6, 8, 0));
        todayScheduleGrid.setOpaque(false);
        refreshSchedulePreviewGrid();

        JPanel gridContainer = new JPanel(new BorderLayout(5, 5));
        gridContainer.setOpaque(false);
        gridContainer.add(new JLabel(I18n.get("today.times.title")), BorderLayout.NORTH);
        gridContainer.add(todayScheduleGrid, BorderLayout.CENTER);

        cardCsv.add(gridContainer, BorderLayout.CENTER);
        content.add(cardCsv);
        content.add(Box.createVerticalStrut(14));

        // 2. صلاة الضحى والتقويم الهجري
        JPanel cardCal = createCardPanel(I18n.get("calendar.section"));
        cardCal.setLayout(new GridBagLayout());
        GridBagConstraints gbc = createGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.35;
        cardCal.add(new JLabel(I18n.get("hijri.adj")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        hijriSpinner = new JSpinner(new SpinnerNumberModel(configManager.getHijriAdjustment(), -2, 2, 1));
        hijriSpinner.setFont(new Font("Segoe UI", Font.BOLD, 14));
        cardCal.add(hijriSpinner, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.35;
        cardCal.add(new JLabel(I18n.get("duha.offset")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        JPanel duhaBox = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        duhaBox.setOpaque(false);
        duhaOffsetSpinner = new JSpinner(new SpinnerNumberModel(configManager.getDuhaOffset(), 5, 45, 1));
        duhaOffsetSpinner.setFont(new Font("Segoe UI", Font.BOLD, 14));
        duhaPreviewLabel = new JLabel();
        duhaPreviewLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        duhaPreviewLabel.setForeground(COLOR_GREEN);
        updateDuhaPreview();
        duhaOffsetSpinner.addChangeListener(e -> updateDuhaPreview());

        duhaBox.add(duhaOffsetSpinner);
        duhaBox.add(new JLabel(I18n.get("iqama.min")));
        duhaBox.add(duhaPreviewLabel);
        cardCal.add(duhaBox, gbc);

        content.add(cardCal);
        content.add(Box.createVerticalStrut(14));

        // 3. Format de l'horloge
        JPanel cardClock = createCardPanel(I18n.get("clock.format"));
        cardClock.setLayout(new FlowLayout(FlowLayout.LEADING, 20, 8));

        clock24Radio = new JRadioButton(I18n.get("clock.24h"), configManager.isClock24h());
        clock12Radio = new JRadioButton(I18n.get("clock.12h"), !configManager.isClock24h());
        clock24Radio.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        clock12Radio.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        clock24Radio.setOpaque(false);
        clock12Radio.setOpaque(false);

        ButtonGroup bg = new ButtonGroup();
        bg.add(clock24Radio);
        bg.add(clock12Radio);
        cardClock.add(clock24Radio);
        cardClock.add(clock12Radio);

        content.add(cardClock);
        return new JScrollPane(content);
    }

    private void updateDuhaPreview() {
        if (scheduleLoader != null && duhaPreviewLabel != null && duhaOffsetSpinner != null) {
            DailyPrayerTimes today = scheduleLoader.getTodaySchedule();
            int offset = (Integer) duhaOffsetSpinner.getValue();
            if (today != null && today.getChourouq() != null) {
                LocalTime duha = today.getDuha(offset);
                duhaPreviewLabel.setText(" → " + I18n.get("duha.preview") + " " + duha.toString());
            }
        }
    }

    private void refreshSchedulePreviewGrid() {
        if (todayScheduleGrid == null) return;
        todayScheduleGrid.removeAll();

        String selectedCsv = (String) (csvFilesCombo != null ? csvFilesCombo.getSelectedItem() : configManager.getCityCsv());
        CsvScheduleLoader loader = scheduleLoader;
        if (selectedCsv != null && !selectedCsv.equals(configManager.getCityCsv())) {
            loader = new CsvScheduleLoader(new File("resources/horaires", selectedCsv));
        }

        DailyPrayerTimes today = (loader != null) ? loader.getTodaySchedule() : null;
        if (today == null) {
            todayScheduleGrid.add(new JLabel("Aucun horaire trouvé pour aujourd'hui."));
            todayScheduleGrid.revalidate();
            todayScheduleGrid.repaint();
            return;
        }

        String[][] prayers = {
                { "الفجر", "Fajr", today.getFajr() != null ? today.getFajr().toString() : "--:--" },
                { "الشروق", "Shuruq", today.getChourouq() != null ? today.getChourouq().toString() : "--:--" },
                { "الظهر", "Dohr", today.getDohr() != null ? today.getDohr().toString() : "--:--" },
                { "العصر", "Asr", today.getAsr() != null ? today.getAsr().toString() : "--:--" },
                { "المغرب", "Maghrib", today.getMaghrib() != null ? today.getMaghrib().toString() : "--:--" },
                { "العشاء", "Icha", today.getIcha() != null ? today.getIcha().toString() : "--:--" }
        };

        for (String[] p : prayers) {
            JPanel chip = new JPanel();
            chip.setLayout(new BoxLayout(chip, BoxLayout.Y_AXIS));
            chip.setBackground(Color.WHITE);
            chip.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                    BorderFactory.createEmptyBorder(6, 6, 6, 6)
            ));

            JLabel arLbl = new JLabel(p[0], SwingConstants.CENTER);
            arLbl.setAlignmentX(0.5f);
            arLbl.setFont(new Font("Traditional Arabic", Font.BOLD, 18));
            arLbl.setForeground(COLOR_CRIMSON_DARK);

            JLabel frLbl = new JLabel(p[1], SwingConstants.CENTER);
            frLbl.setAlignmentX(0.5f);
            frLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            frLbl.setForeground(Color.GRAY);

            JLabel timeLbl = new JLabel(p[2], SwingConstants.CENTER);
            timeLbl.setAlignmentX(0.5f);
            timeLbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
            timeLbl.setForeground(Color.BLACK);

            chip.add(arLbl);
            chip.add(frLbl);
            chip.add(Box.createVerticalStrut(3));
            chip.add(timeLbl);
            todayScheduleGrid.add(chip);
        }

        todayScheduleGrid.revalidate();
        todayScheduleGrid.repaint();
    }

    public static String getMoroccanCityLabel(String fn) {
        if (fn == null) return "";
        return switch (fn.toLowerCase()) {
            case "horaires_casablanca.csv" -> I18n.isFrench() ? "Casablanca (الدار البيضاء)" : "الدار البيضاء (Casablanca)";
            case "horaires_rabat.csv" -> I18n.isFrench() ? "Rabat - Capitale (الرباط)" : "الرباط - العاصمة (Rabat)";
            case "horaires_fes.csv" -> I18n.isFrench() ? "Fès (فاس)" : "فاس (Fès)";
            case "horaires_marrakech.csv" -> I18n.isFrench() ? "Marrakech (مراكش)" : "مراكش (Marrakech)";
            case "horaires_tanger.csv" -> I18n.isFrench() ? "Tanger (طنجة)" : "طنجة (Tanger)";
            case "horaires_agadir.csv" -> I18n.isFrench() ? "Agadir (أكادير)" : "أكادير (Agadir)";
            case "horaires_oujda.csv" -> I18n.isFrench() ? "Oujda (وجدة)" : "وجدة (Oujda)";
            case "horaires_ville.csv" -> I18n.isFrench() ? "Calendrier général (المغرب)" : "تقويم عام (المغرب)";
            default -> fn;
        };
    }

    private String[] scanAvailableCsvFiles() {
        String[] moroccanPriority = {
                "horaires_casablanca.csv",
                "horaires_rabat.csv",
                "horaires_fes.csv",
                "horaires_marrakech.csv",
                "horaires_tanger.csv",
                "horaires_agadir.csv",
                "horaires_oujda.csv"
        };
        List<String> list = new ArrayList<>();
        File dir = new File("resources/horaires");

        for (String mCity : moroccanPriority) {
            File f = new File(dir, mCity);
            if (f.exists()) {
                list.add(mCity);
            }
        }

        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".csv"));
            if (files != null) {
                for (File f : files) {
                    if (!list.contains(f.getName())) {
                        list.add(f.getName());
                    }
                }
            }
        }
        if (list.isEmpty()) {
            list.add("horaires_casablanca.csv");
        }
        return list.toArray(new String[0]);
    }

    // ================= ONGLET 3 : Minuteurs d'Iqama =================
    private JScrollPane buildTab3IqamaTimers() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(16, 20, 16, 20));
        content.setBackground(COLOR_BG_LIGHT);

        // Barre d'application rapide à toutes les prières
        JPanel presetBar = createCardPanel(I18n.get("iqama.apply.all"));
        presetBar.setLayout(new FlowLayout(FlowLayout.LEADING, 12, 6));

        JButton btn10 = createMiniButton("10 " + I18n.get("iqama.min"));
        btn10.addActionListener(e -> setAllIqama(10));
        JButton btn15 = createMiniButton("15 " + I18n.get("iqama.min"));
        btn15.addActionListener(e -> setAllIqama(15));
        JButton btn20 = createMiniButton("20 " + I18n.get("iqama.min"));
        btn20.addActionListener(e -> setAllIqama(20));

        presetBar.add(btn10);
        presetBar.add(btn15);
        presetBar.add(btn20);

        content.add(presetBar);
        content.add(Box.createVerticalStrut(14));

        // 5 Cartes pour les 5 prières
        JPanel prayersGrid = new JPanel(new GridLayout(1, 5, 10, 0));
        prayersGrid.setOpaque(false);

        fajrSpinner = createIqamaSpinner(configManager.getIqamaFajr());
        dohrSpinner = createIqamaSpinner(configManager.getIqamaDohr());
        asrSpinner = createIqamaSpinner(configManager.getIqamaAsr());
        maghribSpinner = createIqamaSpinner(configManager.getIqamaMaghrib());
        ichaSpinner = createIqamaSpinner(configManager.getIqamaIcha());

        // Ordre RTL selon l'arabe
        prayersGrid.add(createPrayerIqamaCard("الفجر", "Fajr", fajrSpinner));
        prayersGrid.add(createPrayerIqamaCard("الظهر", "Dohr", dohrSpinner));
        prayersGrid.add(createPrayerIqamaCard("العصر", "Asr", asrSpinner));
        prayersGrid.add(createPrayerIqamaCard("المغرب", "Maghrib", maghribSpinner));
        prayersGrid.add(createPrayerIqamaCard("العشاء", "Icha", ichaSpinner));

        content.add(prayersGrid);
        return new JScrollPane(content);
    }

    private void setAllIqama(int minutes) {
        fajrSpinner.setValue(minutes);
        dohrSpinner.setValue(minutes);
        asrSpinner.setValue(minutes);
        maghribSpinner.setValue(minutes);
        ichaSpinner.setValue(minutes);
    }

    private JSpinner createIqamaSpinner(int val) {
        JSpinner sp = new JSpinner(new SpinnerNumberModel(val, 1, 60, 1));
        sp.setFont(new Font("Segoe UI", Font.BOLD, 18));
        return sp;
    }

    private JPanel createPrayerIqamaCard(String arName, String frName, JSpinner spinner) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                BorderFactory.createEmptyBorder(12, 10, 12, 10)
        ));

        JLabel arLbl = new JLabel(arName, SwingConstants.CENTER);
        arLbl.setAlignmentX(0.5f);
        arLbl.setFont(new Font("Traditional Arabic", Font.BOLD, 22));
        arLbl.setForeground(COLOR_CRIMSON_DARK);

        JLabel frLbl = new JLabel(frName, SwingConstants.CENTER);
        frLbl.setAlignmentX(0.5f);
        frLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        frLbl.setForeground(Color.GRAY);

        spinner.setAlignmentX(0.5f);
        spinner.setMaximumSize(new Dimension(85, 34));

        JLabel minLbl = new JLabel(I18n.get("iqama.min"), SwingConstants.CENTER);
        minLbl.setAlignmentX(0.5f);
        minLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        minLbl.setForeground(Color.DARK_GRAY);

        // Boutons 10, 15, 20 min
        JPanel quicks = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        quicks.setOpaque(false);
        JButton q10 = createMiniButton("10");
        q10.addActionListener(e -> spinner.setValue(10));
        JButton q15 = createMiniButton("15");
        q15.addActionListener(e -> spinner.setValue(15));
        JButton q20 = createMiniButton("20");
        q20.addActionListener(e -> spinner.setValue(20));
        quicks.add(q10);
        quicks.add(q15);
        quicks.add(q20);

        card.add(arLbl);
        card.add(frLbl);
        card.add(Box.createVerticalStrut(10));
        card.add(spinner);
        card.add(Box.createVerticalStrut(4));
        card.add(minLbl);
        card.add(Box.createVerticalStrut(8));
        card.add(quicks);

        return card;
    }

    // ================= ONGLET 4 : Microphone & Audio =================
    private JScrollPane buildTab4MicrophoneAndAudio() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(16, 20, 16, 20));
        content.setBackground(COLOR_BG_LIGHT);

        // 1. Lecteur d'Adhan Réel (Deux Takbîrs)
        JPanel cardAdhan = createCardPanel(I18n.get("adhan.section"));
        cardAdhan.setLayout(new BorderLayout(12, 10));

        JLabel adhanInfo = new JLabel("● " + I18n.get("adhan.file.info"));
        adhanInfo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        adhanInfo.setForeground(COLOR_CRIMSON_DARK);
        cardAdhan.add(adhanInfo, BorderLayout.NORTH);

        JPanel adhanControls = new JPanel(new FlowLayout(FlowLayout.LEADING, 12, 8));
        adhanControls.setOpaque(false);

        playAdhanPreviewButton = new JButton(I18n.get("adhan.play"));
        playAdhanPreviewButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        playAdhanPreviewButton.setForeground(Color.WHITE);
        playAdhanPreviewButton.setBackground(COLOR_CRIMSON_DARK);
        playAdhanPreviewButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        playAdhanPreviewButton.addActionListener(e -> togglePlayAdhanPreview());

        adhanProgressBar = new JProgressBar(0, 31);
        adhanProgressBar.setPreferredSize(new Dimension(220, 22));
        adhanProgressBar.setForeground(COLOR_GOLD);
        adhanProgressBar.setStringPainted(true);
        adhanProgressBar.setString("00:00 / 00:31");

        adhanTimerLabel = new JLabel("00:00");
        adhanTimerLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));

        adhanControls.add(playAdhanPreviewButton);
        adhanControls.add(adhanProgressBar);

        cardAdhan.add(adhanControls, BorderLayout.CENTER);
        content.add(cardAdhan);
        content.add(Box.createVerticalStrut(14));

        // 2. Détection vocale de l'Iqama au micro
        JPanel cardVoice = createCardPanel(I18n.get("voice.section"));
        cardVoice.setLayout(new GridBagLayout());
        GridBagConstraints gbc = createGbc();

        // Checkbox d'activation
        voiceEnabledCheck = new JCheckBox(I18n.get("voice.enable"), configManager.isVoiceEnabled());
        voiceEnabledCheck.setFont(new Font("Segoe UI", Font.BOLD, 14));
        voiceEnabledCheck.setOpaque(false);
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        cardVoice.add(voiceEnabledCheck, gbc);

        // Seuil RMS
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.35;
        cardVoice.add(new JLabel(I18n.get("voice.threshold")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        int currentThreshold = configManager.getVoiceThreshold();
        thresholdSlider = new JSlider(500, 10000, currentThreshold);
        thresholdSlider.setMajorTickSpacing(2000);
        thresholdSlider.setMinorTickSpacing(500);
        thresholdSlider.setPaintTicks(true);
        thresholdSlider.setPaintLabels(true);
        thresholdSlider.setOpaque(false);

        thresholdValueLabel = new JLabel(String.valueOf(currentThreshold));
        thresholdValueLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        thresholdSlider.addChangeListener(e -> thresholdValueLabel.setText(String.valueOf(thresholdSlider.getValue())));

        JPanel sliderBox = new JPanel(new BorderLayout(10, 0));
        sliderBox.setOpaque(false);
        sliderBox.add(thresholdSlider, BorderLayout.CENTER);
        sliderBox.add(thresholdValueLabel, BorderLayout.LINE_END);
        cardVoice.add(sliderBox, gbc);

        // Vumètre dynamique
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.35;
        cardVoice.add(new JLabel(I18n.get("voice.live")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        micLiveProgressBar = new JProgressBar(0, 10000);
        micLiveProgressBar.setStringPainted(true);
        micLiveProgressBar.setString(I18n.get("mic.inactive"));
        micLiveProgressBar.setPreferredSize(new Dimension(300, 26));
        micLiveProgressBar.setForeground(new Color(40, 167, 69));
        cardVoice.add(micLiveProgressBar, gbc);

        // Bouton tester micro
        gbc.gridx = 1; gbc.gridy = 3;
        micTestButton = new JButton(I18n.get("btn.mic.test"));
        micTestButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        micTestButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        micTestButton.addActionListener(e -> toggleMicTest());
        cardVoice.add(micTestButton, gbc);

        content.add(cardVoice);
        return new JScrollPane(content);
    }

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

        previewAudioPlayer.playAdhan(() -> {
            SwingUtilities.invokeLater(this::stopAdhanPreview);
        });

        if (adhanProgressTimer != null) adhanProgressTimer.stop();
        adhanProgressTimer = new Timer(250, e -> {
            if (previewAudioPlayer != null && previewAudioPlayer.isPlaying()) {
                long posSec = previewAudioPlayer.getMicrosecondPosition() / 1_000_000L;
                long lenSec = Math.max(1, previewAudioPlayer.getMicrosecondLength() / 1_000_000L);
                adhanProgressBar.setMaximum((int) lenSec);
                adhanProgressBar.setValue((int) posSec);
                adhanProgressBar.setString(String.format("%02d:%02d / %02d:%02d", posSec / 60, posSec % 60, lenSec / 60, lenSec % 60));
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

    private void toggleMicTest() {
        if (!isTestingMic) {
            startMicTest();
        } else {
            stopMicTest();
        }
    }

    private void startMicTest() {
        if (testVoiceDetector == null) {
            testVoiceDetector = new IqamaVoiceDetector();
        }
        testVoiceDetector.setThreshold(thresholdSlider.getValue());
        testVoiceDetector.setAudioLevelListener((rms, exceeded) -> {
            micLiveProgressBar.setValue(rms);
            micLiveProgressBar.setString(I18n.get("mic.active") + rms + (exceeded ? I18n.get("mic.exceeded") : ""));
            if (exceeded) {
                micLiveProgressBar.setForeground(new Color(220, 53, 69));
            } else {
                micLiveProgressBar.setForeground(new Color(40, 167, 69));
            }
        });
        testVoiceDetector.startListening(null);
        isTestingMic = true;
        micTestButton.setText(I18n.get("btn.mic.stop"));
    }

    private void stopMicTest() {
        if (testVoiceDetector != null && isTestingMic) {
            testVoiceDetector.stopListening();
            isTestingMic = false;
            micTestButton.setText(I18n.get("btn.mic.test"));
            micLiveProgressBar.setValue(0);
            micLiveProgressBar.setString(I18n.get("mic.inactive"));
        }
    }

    // ================= BARRE INFÉRIEURE D'ACTIONS =================
    private JPanel buildBottomButtonsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER),
                new EmptyBorder(12, 16, 14, 16)
        ));
        panel.setBackground(Color.WHITE);

        // Bouton simulation Adhan & Iqama
        JButton simButton = new JButton(I18n.get("btn.simulate"));
        simButton.setToolTipText(I18n.get("btn.simulate.tip"));
        simButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        simButton.setForeground(COLOR_CRIMSON_DARK);
        simButton.setBackground(new Color(254, 243, 244));
        simButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_CRIMSON_DARK, 1, true),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        simButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        simButton.addActionListener(e -> {
            if (prayerStateController != null) {
                stopAllAudio();
                setVisible(false);
                prayerStateController.startAdhanSequence("dohr");
            }
        });

        // Bouton Restaurer par défaut
        JButton defaultsButton = new JButton(I18n.get("btn.defaults"));
        defaultsButton.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        defaultsButton.addActionListener(e -> resetToDefaults());

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        leftActions.setOpaque(false);
        leftActions.add(simButton);
        leftActions.add(defaultsButton);

        // Boutons Enregistrer et Annuler
        JButton cancelButton = new JButton(I18n.get("btn.cancel"));
        cancelButton.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cancelButton.addActionListener(e -> {
            stopAllAudio();
            dispose();
        });

        JButton saveButton = new JButton("✓ " + I18n.get("btn.save"));
        saveButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        saveButton.setBackground(new Color(34, 139, 34));
        saveButton.setForeground(Color.WHITE);
        saveButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(25, 110, 25), 1, true),
                BorderFactory.createEmptyBorder(7, 18, 7, 18)
        ));
        saveButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        saveButton.addActionListener(e -> saveAndApply());

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 10, 0));
        rightActions.setOpaque(false);
        rightActions.add(cancelButton);
        rightActions.add(saveButton);

        panel.add(leftActions, BorderLayout.LINE_START);
        panel.add(rightActions, BorderLayout.LINE_END);
        return panel;
    }

    private void resetToDefaults() {
        int resp = JOptionPane.showConfirmDialog(this,
                I18n.get("msg.reset.confirm"),
                I18n.get("msg.reset.title"),
                JOptionPane.YES_NO_OPTION);
        if (resp == JOptionPane.YES_OPTION) {
            configManager.initDefaults();
            configManager.save();
            mainFrame.reloadUI(configManager);
            buildUI();
        }
    }

    private void saveAndApply() {
        stopAllAudio();

        // 1. Langue
        String selectedLang = (langComboBox.getSelectedIndex() == 0) ? I18n.LANG_AR : I18n.LANG_FR;
        configManager.setAppLanguage(selectedLang);
        I18n.setLanguage(selectedLang);

        // 2. Mosquée & Textes
        configManager.setMosqueName(mosqueNameField.getText().trim());
        configManager.setQuranVerse(quranVerseField.getText().trim());
        configManager.setWeatherTemp(weatherTempField.getText().trim());
        configManager.setWeatherMinMax(weatherMinMaxField.getText().trim());

        // 3. Horaires & Calendrier
        String selectedCsv = (String) csvFilesCombo.getSelectedItem();
        if (selectedCsv != null && !selectedCsv.equals(configManager.getCityCsv())) {
            configManager.setCityCsv(selectedCsv);
            File newCsvFile = new File("resources/horaires", selectedCsv);
            scheduleLoader.loadFromFile(newCsvFile);
            timeCheckService.refreshTodayTimes();
        }

        configManager.setHijriAdjustment((Integer) hijriSpinner.getValue());
        configManager.setDuhaOffset((Integer) duhaOffsetSpinner.getValue());
        configManager.setClock24h(clock24Radio.isSelected());
        configManager.setAnnouncementText(announcementArea.getText().trim());

        // 4. Minuteurs d'Iqama
        configManager.setIqamaFajr((Integer) fajrSpinner.getValue());
        configManager.setIqamaDohr((Integer) dohrSpinner.getValue());
        configManager.setIqamaAsr((Integer) asrSpinner.getValue());
        configManager.setIqamaMaghrib((Integer) maghribSpinner.getValue());
        configManager.setIqamaIcha((Integer) ichaSpinner.getValue());

        // 5. Microphone
        configManager.setVoiceEnabled(voiceEnabledCheck.isSelected());
        configManager.setVoiceThreshold(thresholdSlider.getValue());

        // 6. Sauvegarde et Rafraîchissement
        configManager.save();
        mainFrame.reloadUI(configManager);

        JOptionPane.showMessageDialog(this,
                I18n.get("msg.saved.body"),
                I18n.get("msg.saved.title"),
                JOptionPane.INFORMATION_MESSAGE);

        dispose();
    }

    // ================= UTILITAIRES DE DESIGN =================
    private JPanel createCardPanel(String title) {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        Border lineBorder = BorderFactory.createLineBorder(COLOR_BORDER, 1, true);
        TitledBorder tb = BorderFactory.createTitledBorder(lineBorder, " " + title + " ");
        tb.setTitleFont(new Font("Segoe UI", Font.BOLD, 13));
        tb.setTitleColor(COLOR_CRIMSON_DARK);
        p.setBorder(BorderFactory.createCompoundBorder(tb, new EmptyBorder(10, 14, 10, 14)));
        return p;
    }

    private JButton createMiniButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        b.setBackground(new Color(245, 246, 248));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)
        ));
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    private GridBagConstraints createGbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.LINE_START;
        return g;
    }
}
