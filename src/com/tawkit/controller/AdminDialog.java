package com.tawkit.controller;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.MainFrame;

import java.awt.BorderLayout;
import java.awt.Color;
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
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * Boîte de dialogue d'administration à 3 onglets.
 * Géré par le Membre 3.
 */
public class AdminDialog extends JDialog {

    private final MainFrame mainFrame;
    private final ConfigManager configManager;
    private final CsvScheduleLoader scheduleLoader;
    private final TimeCheckService timeCheckService;
    private final PrayerStateController prayerStateController;

    // Onglet 1
    private JTextField mosqueNameField;
    private JComboBox<String> csvFilesCombo;
    private JSpinner hijriSpinner;
    private JTextField quranVerseField;
    private JTextField weatherTempField;
    private JTextField weatherMinMaxField;
    private JTextArea announcementArea;

    // Onglet 2
    private JSpinner fajrSpinner;
    private JSpinner dohrSpinner;
    private JSpinner asrSpinner;
    private JSpinner maghribSpinner;
    private JSpinner ichaSpinner;

    // Onglet 3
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
        super(parent, "Administration & Paramètres - Tawkit Desktop", true);
        this.mainFrame = parent;
        this.configManager = configManager;
        this.scheduleLoader = scheduleLoader;
        this.timeCheckService = timeCheckService;
        this.prayerStateController = prayerStateController;

        setSize(760, 620);
        setMinimumSize(new Dimension(680, 540));
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 14));

        tabbedPane.addTab(" Mosquée, Date & Météo ", buildTab1MosqueAndCity());
        tabbedPane.addTab(" Minuteurs d'Iqama ", buildTab2IqamaTimers());
        tabbedPane.addTab(" Microphone & Calibrage ", buildTab3Microphone());

        add(tabbedPane, BorderLayout.CENTER);
        add(buildBottomButtonsPanel(), BorderLayout.SOUTH);

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                stopMicTest();
            }
        });
    }

    // ================= ONGLET 1 : Mosquée, Verset & Météo =================
    private JPanel buildTab1MosqueAndCity() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 25, 15, 25));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // 1. Nom de la mosquée
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
        panel.add(new JLabel("Nom de la Mosquée (Arabe / Fr) :"), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        mosqueNameField = new JTextField(configManager.getMosqueName(), 25);
        mosqueNameField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        panel.add(mosqueNameField, gbc);

        // 2. Verset coranique
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3;
        panel.add(new JLabel("Verset coranique affiché :"), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        quranVerseField = new JTextField(configManager.getQuranVerse(), 25);
        quranVerseField.setFont(new Font("Traditional Arabic", Font.BOLD, 18));
        panel.add(quranVerseField, gbc);

        // 3. Météo (Température & Min/Max)
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.3;
        panel.add(new JLabel("Température & Min/Max :"), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        JPanel weatherPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        weatherTempField = new JTextField(configManager.getWeatherTemp(), 6);
        weatherMinMaxField = new JTextField(configManager.getWeatherMinMax(), 8);
        weatherPanel.add(new JLabel("Actuelle :"));
        weatherPanel.add(weatherTempField);
        weatherPanel.add(new JLabel("Min/Max :"));
        weatherPanel.add(weatherMinMaxField);
        panel.add(weatherPanel, gbc);

        // 4. Fichier CSV
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.3;
        panel.add(new JLabel("Fichier CSV (Horaires annuels) :"), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        csvFilesCombo = new JComboBox<>(scanAvailableCsvFiles());
        csvFilesCombo.setSelectedItem(configManager.getCityCsv());
        panel.add(csvFilesCombo, gbc);

        // 5. Ajustement hégirien (-2 à +2 jours)
        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0.3;
        panel.add(new JLabel("Ajustement date Hégirienne (jours) :"), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7;
        hijriSpinner = new JSpinner(new SpinnerNumberModel(configManager.getHijriAdjustment(), -2, 2, 1));
        panel.add(hijriSpinner, gbc);

        // 6. Hadiths / Annonces
        gbc.gridx = 0; gbc.gridy = 5; gbc.weightx = 0.3;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        panel.add(new JLabel("Bandeau de hadiths (séparés par '|') :"), gbc);

        gbc.gridx = 1; gbc.weightx = 0.7; gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        announcementArea = new JTextArea(configManager.getAnnouncementText(), 3, 25);
        announcementArea.setFont(new Font("Traditional Arabic", Font.PLAIN, 16));
        announcementArea.setLineWrap(true);
        announcementArea.setWrapStyleWord(true);
        panel.add(new JScrollPane(announcementArea), gbc);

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

    // ================= ONGLET 2 : Minuteurs d'Iqama =================
    private JPanel buildTab2IqamaTimers() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 12, 12, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel infoLabel = new JLabel("<html><b>Réglez le temps d'attente avant l'Iqama (affiché au sommet de chaque arche, ex: 10') :</b></html>");
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(infoLabel, gbc);

        gbc.gridwidth = 1;

        // Fajr
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Fajr (الفجر) :"), gbc);
        fajrSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaFajr(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(fajrSpinner, gbc);

        // Dohr
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Dohr (الظهر) :"), gbc);
        dohrSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaDohr(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(dohrSpinner, gbc);

        // Asr
        gbc.gridx = 0; gbc.gridy = 3;
        panel.add(new JLabel("Asr (العصر) :"), gbc);
        asrSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaAsr(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(asrSpinner, gbc);

        // Maghrib
        gbc.gridx = 0; gbc.gridy = 4;
        panel.add(new JLabel("Maghrib (المغرب) :"), gbc);
        maghribSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaMaghrib(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(maghribSpinner, gbc);

        // Icha
        gbc.gridx = 0; gbc.gridy = 5;
        panel.add(new JLabel("Icha (العشاء) :"), gbc);
        ichaSpinner = new JSpinner(new SpinnerNumberModel(configManager.getIqamaIcha(), 1, 60, 1));
        gbc.gridx = 1;
        panel.add(ichaSpinner, gbc);

        return panel;
    }

    // ================= ONGLET 3 : Microphone & Calibrage =================
    private JPanel buildTab3Microphone() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // 1. Case à cocher Activer détection
        voiceEnabledCheck = new JCheckBox("Activer la détection vocale de l'Iqama", configManager.isVoiceEnabled());
        voiceEnabledCheck.setFont(new Font("Segoe UI", Font.BOLD, 14));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(voiceEnabledCheck, gbc);

        // 2. Curseur JSlider pour le seuil RMS
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Seuil de déclenchement (RMS) :"), gbc);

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
        sliderBox.add(thresholdValueLabel, BorderLayout.EAST);

        gbc.gridx = 1;
        panel.add(sliderBox, gbc);

        // 3. Barre JProgressBar pour tester le micro en direct
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Volume micro en direct :"), gbc);

        micLiveProgressBar = new JProgressBar(0, 10000);
        micLiveProgressBar.setStringPainted(true);
        micLiveProgressBar.setString("Micro inactif (Cliquez sur Tester)");
        micLiveProgressBar.setPreferredSize(new Dimension(280, 25));
        micLiveProgressBar.setForeground(new Color(40, 167, 69));

        gbc.gridx = 1;
        panel.add(micLiveProgressBar, gbc);

        // 4. Bouton Tester / Arrêter le test micro
        micTestButton = new JButton("Tester le microphone en direct");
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
            micLiveProgressBar.setString("Niveau RMS : " + rms + (exceeded ? " [SEUIL DÉPASSÉ]" : ""));
            if (exceeded) {
                micLiveProgressBar.setForeground(new Color(220, 53, 69));
            } else {
                micLiveProgressBar.setForeground(new Color(40, 167, 69));
            }
        });
        testVoiceDetector.startListening(null);
        isTestingMic = true;
        micTestButton.setText("Arrêter le test du microphone");
    }

    private void stopMicTest() {
        if (testVoiceDetector != null && isTestingMic) {
            testVoiceDetector.stopListening();
            isTestingMic = false;
            micTestButton.setText("Tester le microphone en direct");
            micLiveProgressBar.setValue(0);
            micLiveProgressBar.setString("Micro inactif");
        }
    }

    // ================= PANNEAU DE BOUTONS INFÉRIEURS =================
    private JPanel buildBottomButtonsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 20, 15, 20));

        JButton simButton = new JButton("▶ Simuler Adhan maintenant");
        simButton.setToolTipText("Déclenche immédiatement le cycle complet Adhan -> Écran Noir pour tester l'installation");
        simButton.addActionListener(e -> {
            if (prayerStateController != null) {
                stopMicTest();
                setVisible(false);
                prayerStateController.startAdhanSequence("dohr");
            }
        });

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        JButton cancelButton = new JButton("Annuler");
        cancelButton.addActionListener(e -> {
            stopMicTest();
            dispose();
        });

        JButton saveButton = new JButton("Enregistrer");
        saveButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        saveButton.setBackground(new Color(40, 167, 69));
        saveButton.setForeground(Color.WHITE);
        saveButton.addActionListener(e -> saveAndApply());

        rightButtons.add(cancelButton);
        rightButtons.add(saveButton);

        panel.add(simButton, BorderLayout.WEST);
        panel.add(rightButtons, BorderLayout.EAST);
        return panel;
    }

    private void saveAndApply() {
        stopMicTest();

        configManager.setMosqueName(mosqueNameField.getText().trim());
        configManager.setQuranVerse(quranVerseField.getText().trim());
        configManager.setWeatherTemp(weatherTempField.getText().trim());
        configManager.setWeatherMinMax(weatherMinMaxField.getText().trim());

        String selectedCsv = (String) csvFilesCombo.getSelectedItem();
        if (selectedCsv != null && !selectedCsv.equals(configManager.getCityCsv())) {
            configManager.setCityCsv(selectedCsv);
            File newCsvFile = new File("resources/horaires", selectedCsv);
            scheduleLoader.loadFromFile(newCsvFile);
            timeCheckService.refreshTodayTimes();
        }

        configManager.setHijriAdjustment((Integer) hijriSpinner.getValue());
        configManager.setAnnouncementText(announcementArea.getText().trim());

        configManager.setIqamaFajr((Integer) fajrSpinner.getValue());
        configManager.setIqamaDohr((Integer) dohrSpinner.getValue());
        configManager.setIqamaAsr((Integer) asrSpinner.getValue());
        configManager.setIqamaMaghrib((Integer) maghribSpinner.getValue());
        configManager.setIqamaIcha((Integer) ichaSpinner.getValue());

        configManager.setVoiceEnabled(voiceEnabledCheck.isSelected());
        configManager.setVoiceThreshold(thresholdSlider.getValue());

        configManager.save();
        mainFrame.reloadUI(configManager);

        JOptionPane.showMessageDialog(this,
                "Paramètres enregistrés avec succès !",
                "Configuration appliquée",
                JOptionPane.INFORMATION_MESSAGE);

        dispose();
    }
}
