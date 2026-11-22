package com.tawkit.controller;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.MainFrame;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.ButtonGroup;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

/**
 * نافذة الإدارة والتحكم الشاملة - تدعم اللغتين العربية والفرنسية بالكامل.
 * Boîte de dialogue d'administration bilingue (Arabe / Français).
 * Géré par le Membre 3.
 */
public class AdminDialog extends JDialog {

    private final MainFrame mainFrame;
    private final ConfigManager configManager;
    private final CsvScheduleLoader scheduleLoader;
    private final TimeCheckService timeCheckService;
    private final PrayerStateController prayerStateController;

    // Sélecteur de langue
    private JComboBox<String> langComboBox;

    // Onglets & Conteneurs
    private JTabbedPane tabbedPane;
    private JPanel topBarPanel;
    private JPanel bottomButtonsPanel;

    // Onglet 1 : Mosquée & Annonces
    private JTextField mosqueNameField;
    private JComboBox<String> quranVersePresetCombo;
    private JTextField quranVerseField;
    private JTextField weatherTempField;
    private JTextField weatherMinMaxField;
    private JTextArea announcementArea;

    // Onglet 2 : Horaires & Calendrier
    private JComboBox<String> csvFilesCombo;
    private JSpinner hijriSpinner;
    private JSpinner duhaOffsetSpinner;
    private JRadioButton clock24Radio;
    private JRadioButton clock12Radio;

    // Onglet 3 : Minuteurs d'Iqama
    private JSpinner fajrSpinner;
    private JSpinner dohrSpinner;
    private JSpinner asrSpinner;
    private JSpinner maghribSpinner;
    private JSpinner ichaSpinner;

    // Onglet 4 : Microphone & Audio
    private JCheckBox voiceEnabledCheck;
    private JSlider thresholdSlider;
    private JLabel thresholdValueLabel;
    private JProgressBar micLiveProgressBar;
    private JButton micTestButton;
    private boolean isTestingMic = false;
    private IqamaVoiceDetector testVoiceDetector;

    // Boutons de bas de page
    private JButton saveButton;
    private JButton defaultsButton;
    private JButton cancelButton;
    private JButton simButton;

    public AdminDialog(MainFrame parent, ConfigManager configManager,
                       CsvScheduleLoader scheduleLoader, TimeCheckService timeCheckService,
                       PrayerStateController prayerStateController) {
        super(parent, I18n.get("admin.title"), true);
        this.mainFrame = parent;
        this.configManager = configManager;
        this.scheduleLoader = scheduleLoader;
        this.timeCheckService = timeCheckService;
        this.prayerStateController = prayerStateController;

        setSize(780, 640);
        setMinimumSize(new Dimension(720, 580));
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        buildUI();

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                stopMicTest();
            }
        });
    }

    private void buildUI() {
        getContentPane().removeAll();

        // 1. Barre supérieure : Sélecteur de langue
        topBarPanel = buildLanguageBar();
        add(topBarPanel, BorderLayout.NORTH);

        // 2. Onglets de configuration
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 14));

        tabbedPane.addTab(I18n.get("tab.mosque"), buildTab1MosqueAndAnnouncements());
        tabbedPane.addTab(I18n.get("tab.schedule"), buildTab2ScheduleAndCalendar());
        tabbedPane.addTab(I18n.get("tab.iqama"), buildTab3IqamaTimers());
        tabbedPane.addTab(I18n.get("tab.audio"), buildTab4MicrophoneAndAudio());

        add(tabbedPane, BorderLayout.CENTER);

        // 3. Barre inférieure de validation
        bottomButtonsPanel = buildBottomButtonsPanel();
        add(bottomButtonsPanel, BorderLayout.SOUTH);

        // Appliquer l'orientation RTL ou LTR selon la langue choisie
        applyOrientation(I18n.isArabic() ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT);

        setTitle(I18n.get("admin.title"));
        revalidate();
        repaint();
    }

    private JPanel buildLanguageBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEADING, 15, 8));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 200, 200)));

        JLabel langLabel = new JLabel(I18n.get("lang.label"));
        langLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));

        String[] langs = { "العربية (Arabic)", "Français (French)" };
        langComboBox = new JComboBox<>(langs);
        langComboBox.setSelectedIndex(I18n.isArabic() ? 0 : 1);
        langComboBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        langComboBox.addActionListener(e -> onLanguageChanged());

        bar.add(langLabel);
        bar.add(langComboBox);
        return bar;
    }

    private void onLanguageChanged() {
        String selectedLang = (langComboBox.getSelectedIndex() == 0) ? I18n.LANG_AR : I18n.LANG_FR;
        if (!selectedLang.equalsIgnoreCase(I18n.getCurrentLang())) {
            I18n.setLanguage(selectedLang);
            configManager.setAppLanguage(selectedLang);
            buildUI();
        }
    }

    private void applyOrientation(ComponentOrientation orientation) {
        applyComponentOrientation(orientation);
    }

    // ================= ONGLET 1 : Mosquée & Annonces =================
    private JPanel buildTab1MosqueAndAnnouncements() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;

        // 1. Nom de la mosquée
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
        panel.add(new JLabel(I18n.get("mosque.name")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        mosqueNameField = new JTextField(configManager.getMosqueName(), 25);
        mosqueNameField.setFont(new Font("Traditional Arabic", Font.BOLD, 18));
        mosqueNameField.setToolTipText(I18n.get("mosque.name.tip"));
        panel.add(mosqueNameField, gbc);

        // 2. Verset coranique
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3;
        panel.add(new JLabel(I18n.get("quran.verse")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        JPanel quranPanel = new JPanel(new BorderLayout(5, 5));
        String[] quranPresets = {
                "﴿ وَمَن يُؤْمِن بِٱللَّهِ يَهْدِ قَلْبَهُۥ ﴾",
                "﴿ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ ﴾",
                "﴿ وَأَقِمِ ٱلصَّلَوٰةَ إِنَّ ٱلصَّلَوٰةَ تَنْهَىٰ عَنِ ٱلْفَحْشَآءِ وَٱلْمُنكَرِ ﴾",
                "﴿ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ ﴾",
                "﴿ إِنَّ ٱلصَّلَوٰةَ كَانَتْ عَلَى ٱلْمُؤْمِنِينَ كِتَٰبًا مَّوْقُوتًا ﴾"
        };
        quranVersePresetCombo = new JComboBox<>(quranPresets);
        quranVersePresetCombo.setFont(new Font("Traditional Arabic", Font.BOLD, 16));
        quranVersePresetCombo.setEditable(false);
        quranVersePresetCombo.setSelectedItem(configManager.getQuranVerse());

        quranVerseField = new JTextField(configManager.getQuranVerse(), 25);
        quranVerseField.setFont(new Font("Traditional Arabic", Font.BOLD, 18));
        quranVersePresetCombo.addActionListener(e -> {
            String sel = (String) quranVersePresetCombo.getSelectedItem();
            if (sel != null) quranVerseField.setText(sel);
        });

        quranPanel.add(quranVersePresetCombo, BorderLayout.NORTH);
        quranPanel.add(quranVerseField, BorderLayout.CENTER);
        panel.add(quranPanel, gbc);

        // 3. Météo
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.3;
        panel.add(new JLabel(I18n.get("weather.title")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        JPanel weatherPanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        weatherTempField = new JTextField(configManager.getWeatherTemp(), 6);
        weatherMinMaxField = new JTextField(configManager.getWeatherMinMax(), 8);
        weatherPanel.add(new JLabel(I18n.get("weather.current")));
        weatherPanel.add(weatherTempField);
        weatherPanel.add(new JLabel(I18n.get("weather.minmax")));
        weatherPanel.add(weatherMinMaxField);
        panel.add(weatherPanel, gbc);

        // 4. Hadiths / Annonces
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.3;
        gbc.anchor = GridBagConstraints.FIRST_LINE_START;
        panel.add(new JLabel(I18n.get("announcements")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7; gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        announcementArea = new JTextArea(configManager.getAnnouncementText(), 4, 25);
        announcementArea.setFont(new Font("Traditional Arabic", Font.PLAIN, 17));
        announcementArea.setLineWrap(true);
        announcementArea.setWrapStyleWord(true);
        panel.add(new JScrollPane(announcementArea), gbc);

        return panel;
    }

    // ================= ONGLET 2 : Horaires & Calendrier =================
    private JPanel buildTab2ScheduleAndCalendar() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;

        // 1. Fichier CSV
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.35;
        panel.add(new JLabel(I18n.get("city.csv")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        csvFilesCombo = new JComboBox<>(scanAvailableCsvFiles());
        csvFilesCombo.setSelectedItem(configManager.getCityCsv());
        panel.add(csvFilesCombo, gbc);

        // 2. Décalage Hégirien
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.35;
        panel.add(new JLabel(I18n.get("hijri.adj")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        hijriSpinner = new JSpinner(new SpinnerNumberModel(configManager.getHijriAdjustment(), -2, 2, 1));
        panel.add(hijriSpinner, gbc);

        // 3. Délai Duha après Shuruq
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.35;
        panel.add(new JLabel(I18n.get("duha.offset")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        duhaOffsetSpinner = new JSpinner(new SpinnerNumberModel(configManager.getDuhaOffset(), 5, 45, 1));
        panel.add(duhaOffsetSpinner, gbc);

        // 4. Format de l'horloge
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.35;
        panel.add(new JLabel(I18n.get("clock.format")), gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        JPanel radioPanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        clock24Radio = new JRadioButton(I18n.get("clock.24h"), configManager.isClock24h());
        clock12Radio = new JRadioButton(I18n.get("clock.12h"), !configManager.isClock24h());
        ButtonGroup bg = new ButtonGroup();
        bg.add(clock24Radio);
        bg.add(clock12Radio);
        radioPanel.add(clock24Radio);
        radioPanel.add(clock12Radio);
        panel.add(radioPanel, gbc);

        return panel;
    }

    private String[] scanAvailableCsvFiles() {
        List<String> list = new ArrayList<>();
        File dir = new File("resources/horaires");
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".csv"));
            if (files != null) {
                for (File f : files) {
                    list.add(f.getName());
                }
            }
        }
        if (list.isEmpty()) {
            list.add("horaires_ville.csv");
        }
        return list.toArray(new String[0]);
    }

    // ================= ONGLET 3 : Minuteurs d'Iqama =================
    private JPanel buildTab3IqamaTimers() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 25, 15, 25));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel infoLabel = new JLabel("<html><b>" + I18n.get("iqama.header") + "</b></html>");
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(infoLabel, gbc);

        gbc.gridwidth = 1;

        // Fajr
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel(I18n.get("fajr")), gbc);
        fajrSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaFajr(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(fajrSpinner, gbc);

        // Dohr
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel(I18n.get("dohr")), gbc);
        dohrSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaDohr(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(dohrSpinner, gbc);

        // Asr
        gbc.gridx = 0; gbc.gridy = 3;
        panel.add(new JLabel(I18n.get("asr")), gbc);
        asrSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaAsr(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(asrSpinner, gbc);

        // Maghrib
        gbc.gridx = 0; gbc.gridy = 4;
        panel.add(new JLabel(I18n.get("maghrib")), gbc);
        maghribSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaMaghrib(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(maghribSpinner, gbc);

        // Icha
        gbc.gridx = 0; gbc.gridy = 5;
        panel.add(new JLabel(I18n.get("icha")), gbc);
        ichaSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaIcha(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(ichaSpinner, gbc);

        return panel;
    }

    // ================= ONGLET 4 : Microphone & Audio =================
    private JPanel buildTab4MicrophoneAndAudio() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 25, 15, 25));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;

        // 1. Activation
        voiceEnabledCheck = new JCheckBox(I18n.get("voice.enable"), configManager.isVoiceEnabled());
        voiceEnabledCheck.setFont(new Font("Segoe UI", Font.BOLD, 14));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(voiceEnabledCheck, gbc);

        // 2. Seuil RMS
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel(I18n.get("voice.threshold")), gbc);

        int currentThreshold = configManager.getVoiceThreshold();
        thresholdSlider = new JSlider(500, 10000, currentThreshold);
        thresholdSlider.setMajorTickSpacing(2000);
        thresholdSlider.setMinorTickSpacing(500);
        thresholdSlider.setPaintTicks(true);
        thresholdSlider.setPaintLabels(true);

        thresholdValueLabel = new JLabel(String.valueOf(currentThreshold));
        thresholdSlider.addChangeListener(e -> thresholdValueLabel.setText(String.valueOf(thresholdSlider.getValue())));

        JPanel sliderBox = new JPanel(new BorderLayout(10, 0));
        sliderBox.add(thresholdSlider, BorderLayout.CENTER);
        sliderBox.add(thresholdValueLabel, BorderLayout.LINE_END);

        gbc.gridx = 1;
        panel.add(sliderBox, gbc);

        // 3. Vumètre
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel(I18n.get("voice.live")), gbc);

        micLiveProgressBar = new JProgressBar(0, 10000);
        micLiveProgressBar.setStringPainted(true);
        micLiveProgressBar.setString(I18n.get("mic.inactive"));
        micLiveProgressBar.setPreferredSize(new Dimension(280, 26));
        micLiveProgressBar.setForeground(new Color(40, 167, 69));

        gbc.gridx = 1;
        panel.add(micLiveProgressBar, gbc);

        // 4. Bouton Tester Micro
        micTestButton = new JButton(I18n.get("btn.mic.test"));
        micTestButton.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        micTestButton.addActionListener(e -> toggleMicTest());

        gbc.gridx = 1; gbc.gridy = 3;
        panel.add(micTestButton, gbc);

        return panel;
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
        panel.setBorder(BorderFactory.createEmptyBorder(10, 15, 12, 15));

        // Bouton simulation Adhan
        simButton = new JButton(I18n.get("btn.simulate"));
        simButton.setToolTipText(I18n.get("btn.simulate.tip"));
        simButton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        simButton.addActionListener(e -> {
            if (prayerStateController != null) {
                stopMicTest();
                setVisible(false);
                prayerStateController.startAdhanSequence("dohr");
            }
        });

        // Bouton Restaurer par défaut
        defaultsButton = new JButton(I18n.get("btn.defaults"));
        defaultsButton.addActionListener(e -> resetToDefaults());

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        leftActions.add(simButton);
        leftActions.add(defaultsButton);

        // Boutons Enregistrer et Annuler
        cancelButton = new JButton(I18n.get("btn.cancel"));
        cancelButton.addActionListener(e -> {
            stopMicTest();
            dispose();
        });

        saveButton = new JButton(I18n.get("btn.save"));
        saveButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        saveButton.setBackground(new Color(40, 167, 69));
        saveButton.setForeground(Color.WHITE);
        saveButton.addActionListener(e -> saveAndApply());

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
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
        stopMicTest();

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
}
