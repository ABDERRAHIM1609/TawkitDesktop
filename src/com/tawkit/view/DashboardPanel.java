package com.tawkit.view;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Tableau de bord principal bilingue (Arabe & Français) :
 * - Thème Rouge Impérial / Rubis avec motif géométrique islamique en filigrane
 * - Date bilingue Hégirienne & Grégorienne centrée
 * - Horloge géante blanche avec secondes et صباحاً / مساءً (ou Matin / Soir)
 * - Widget circulaire Shuruq & Duha en haut à droite
 * - Emblème mosquée et croissant à gauche
 * - Compte à rebours circulaire vers le prochain événement à droite
 * - Verset coranique calligraphié au centre ﴿ ... ﴾
 * - 5 cartes en arches de Mihrab bilingues avec minuteur d'Iqama (10')
 * - Hadith tournant du Prophète ﷺ au bas
 * Géré par le Membre 2.
 */
public class DashboardPanel extends JPanel {

    private final ConfigManager configManager;
    private final TimeCheckService timeCheckService;

    // Éléments d'en-tête
    private final JLabel dateLineLabel;
    private final JLabel mosqueNameLabel;
    private final JLabel shuruqTimeLabel;
    private final JLabel duhaTimeLabel;
    private final JLabel weatherTempLabel;
    private final JLabel weatherMinMaxLabel;

    // Horloge principale & widgets héros
    private final JLabel clockHourMinLabel;
    private final JLabel clockSecondsLabel;
    private final JLabel clockAmPmLabel;
    private final JLabel countdownTimeLabel = new JLabel("0:24", SwingConstants.CENTER);
    private final JLabel countdownTargetLabel = new JLabel("المتبقي لشروق", SwingConstants.CENTER);

    // Verset coranique et Hadith
    private final JLabel quranVerseLabel;
    private final JLabel hadithTickerLabel;

    // Cartes de prières
    private final JPanel cardsGridContainer;
    private final Map<String, PrayerCardPanel> cardMap = new LinkedHashMap<>();

    // Couleurs de la charte visuelle
    private static final Color BG_TOP = new Color(118, 12, 24);
    private static final Color BG_BOTTOM = new Color(60, 4, 10);
    private static final Color GOLD_TEXT = new Color(248, 222, 128);
    private static final Color GOLD_MUTED = new Color(212, 175, 55, 190);
    private static final Color WHITE_GLOW = Color.WHITE;

    private static final DateTimeFormatter CLOCK_24_FMT = DateTimeFormatter.ofPattern("H:mm");
    private static final DateTimeFormatter CLOCK_12_FMT = DateTimeFormatter.ofPattern("h:mm");
    private static final DateTimeFormatter SEC_FMT = DateTimeFormatter.ofPattern("ss");
    private static final DateTimeFormatter TIME_SIMPLE_FMT = DateTimeFormatter.ofPattern("H:mm");

    private Runnable onMenuClick;
    private final List<String> hadithList = new java.util.ArrayList<>();
    private int hadithIndex = 0;

    public DashboardPanel(ConfigManager configManager, DailyPrayerTimes initialTimes,
                          TimeCheckService timeCheckService) {
        this.configManager = configManager;
        this.timeCheckService = timeCheckService;

        setLayout(new BorderLayout(0, 8));
        setOpaque(true);
        setBorder(new EmptyBorder(14, 25, 12, 25));

        // ================= 1. EN-TÊTE SUPÉRIEUR (TOP BAR) =================
        JPanel topBar = new JPanel(new BorderLayout(20, 0));
        topBar.setOpaque(false);

        // A. Côté Gauche : Menu Hamburger, Drapeau et Météo
        JPanel topLeftPanel = new JPanel();
        topLeftPanel.setLayout(new BoxLayout(topLeftPanel, BoxLayout.Y_AXIS));
        topLeftPanel.setOpaque(false);

        JPanel menuAndFlagRow = new JPanel();
        menuAndFlagRow.setLayout(new BoxLayout(menuAndFlagRow, BoxLayout.X_AXIS));
        menuAndFlagRow.setOpaque(false);

        JButton menuButton = createHamburgerButton();
        JPanel moroccoFlag = createMoroccoFlagBadge();
        JPanel palestineFlag = createPalestineFlagBadge();

        menuAndFlagRow.add(menuButton);
        menuAndFlagRow.add(Box.createHorizontalStrut(8));
        menuAndFlagRow.add(moroccoFlag);
        menuAndFlagRow.add(Box.createHorizontalStrut(6));
        menuAndFlagRow.add(palestineFlag);

        JPanel weatherRow = new JPanel();
        weatherRow.setLayout(new BoxLayout(weatherRow, BoxLayout.X_AXIS));
        weatherRow.setOpaque(false);

        weatherTempLabel = new JLabel(configManager.getWeatherTemp());
        weatherTempLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        weatherTempLabel.setForeground(WHITE_GLOW);

        JPanel weatherIcon = createVectorWeatherIcon();

        weatherMinMaxLabel = new JLabel("  " + configManager.getWeatherMinMax());
        weatherMinMaxLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        weatherMinMaxLabel.setForeground(GOLD_TEXT);

        weatherRow.add(weatherTempLabel);
        weatherRow.add(Box.createHorizontalStrut(5));
        weatherRow.add(weatherIcon);
        weatherRow.add(weatherMinMaxLabel);

        topLeftPanel.add(menuAndFlagRow);
        topLeftPanel.add(Box.createVerticalStrut(3));
        topLeftPanel.add(weatherRow);

        // B. Centre : Date Bilingue + Nom de la mosquée
        JPanel topCenterPanel = new JPanel();
        topCenterPanel.setLayout(new BoxLayout(topCenterPanel, BoxLayout.Y_AXIS));
        topCenterPanel.setOpaque(false);

        dateLineLabel = new JLabel(timeCheckService.getFormattedDateLine(), SwingConstants.CENTER);
        dateLineLabel.setAlignmentX(0.5f);
        dateLineLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 26));
        if (dateLineLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            dateLineLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        }
        dateLineLabel.setForeground(WHITE_GLOW);

        mosqueNameLabel = new JLabel(configManager.getMosqueName(), SwingConstants.CENTER);
        mosqueNameLabel.setAlignmentX(0.5f);
        mosqueNameLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 32));
        if (mosqueNameLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            mosqueNameLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        }
        mosqueNameLabel.setForeground(GOLD_TEXT);

        topCenterPanel.add(dateLineLabel);
        topCenterPanel.add(Box.createVerticalStrut(2));
        topCenterPanel.add(mosqueNameLabel);

        // C. Côté Droit : Shuruq et Duha
        JPanel topRightPanel = new JPanel();
        topRightPanel.setLayout(new BoxLayout(topRightPanel, BoxLayout.Y_AXIS));
        topRightPanel.setOpaque(false);

        String shuruqPrefix = I18n.isFrench() ? "Shuruq " : "الشروق ";
        String duhaPrefix = I18n.isFrench() ? "Duha " : "الضحى ";

        String shuruqStr = (initialTimes != null) ? initialTimes.getChourouq().format(TIME_SIMPLE_FMT) : "6:59";
        String duhaStr = (initialTimes != null) ? initialTimes.getDuha(configManager.getDuhaOffset()).format(TIME_SIMPLE_FMT) : "7:14";

        shuruqTimeLabel = new JLabel(shuruqPrefix + shuruqStr, SwingConstants.RIGHT);
        shuruqTimeLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 21));
        shuruqTimeLabel.setForeground(GOLD_TEXT);
        shuruqTimeLabel.setAlignmentX(1.0f);

        duhaTimeLabel = new JLabel(duhaPrefix + duhaStr, SwingConstants.RIGHT);
        duhaTimeLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 21));
        duhaTimeLabel.setForeground(GOLD_TEXT);
        duhaTimeLabel.setAlignmentX(1.0f);

        topRightPanel.add(shuruqTimeLabel);
        topRightPanel.add(Box.createVerticalStrut(2));
        topRightPanel.add(duhaTimeLabel);

        topBar.add(topLeftPanel, BorderLayout.WEST);
        topBar.add(topCenterPanel, BorderLayout.CENTER);
        topBar.add(topRightPanel, BorderLayout.EAST);

        // ================= 2. SECTION CENTRALE HÉROS (HORLOGE & WIDGETS) =================
        JPanel heroSection = new JPanel(new BorderLayout(15, 0));
        heroSection.setOpaque(false);
        heroSection.setPreferredSize(new Dimension(1000, 150));

        // Widget gauche : Emblème Croissant & Mosquée
        JPanel mosqueEmblemWidget = createMosqueEmblemWidget();

        // Widget centre : Horloge géante avec secondes et AM/PM
        LocalTime now = LocalTime.now();
        DateTimeFormatter clockFmt = configManager.isClock24h() ? CLOCK_24_FMT : CLOCK_12_FMT;
        clockHourMinLabel = new JLabel(now.format(clockFmt));
        clockHourMinLabel.setFont(new Font("Segoe UI", Font.BOLD, 105));
        clockHourMinLabel.setForeground(WHITE_GLOW);

        JPanel secondsAndAmPmPanel = new JPanel();
        secondsAndAmPmPanel.setLayout(new BoxLayout(secondsAndAmPmPanel, BoxLayout.Y_AXIS));
        secondsAndAmPmPanel.setOpaque(false);

        clockSecondsLabel = new JLabel(now.format(SEC_FMT));
        clockSecondsLabel.setFont(new Font("Segoe UI", Font.BOLD, 38));
        clockSecondsLabel.setForeground(WHITE_GLOW);

        clockAmPmLabel = new JLabel(TimeCheckService.getAmPmLabel(now));
        clockAmPmLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 24));
        if (clockAmPmLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            clockAmPmLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        }
        clockAmPmLabel.setForeground(GOLD_TEXT);

        secondsAndAmPmPanel.add(Box.createVerticalGlue());
        secondsAndAmPmPanel.add(clockSecondsLabel);
        secondsAndAmPmPanel.add(clockAmPmLabel);
        secondsAndAmPmPanel.add(Box.createVerticalGlue());

        JPanel centerClockWrapper = new JPanel();
        centerClockWrapper.setLayout(new BoxLayout(centerClockWrapper, BoxLayout.X_AXIS));
        centerClockWrapper.setOpaque(false);
        centerClockWrapper.add(Box.createHorizontalGlue());
        centerClockWrapper.add(clockHourMinLabel);
        centerClockWrapper.add(Box.createHorizontalStrut(14));
        centerClockWrapper.add(secondsAndAmPmPanel);
        centerClockWrapper.add(Box.createHorizontalGlue());

        // Widget droit : Compte à rebours circulaire
        JPanel countdownCircleWidget = createCountdownCircleWidget();

        heroSection.add(mosqueEmblemWidget, BorderLayout.WEST);
        heroSection.add(centerClockWrapper, BorderLayout.CENTER);
        heroSection.add(countdownCircleWidget, BorderLayout.EAST);

        // ================= 3. VERSET CORANIQUE DU JOUR =================
        JPanel versePanel = new JPanel(new BorderLayout());
        versePanel.setOpaque(false);
        quranVerseLabel = new JLabel(configManager.getQuranVerse(), SwingConstants.CENTER);
        quranVerseLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 38));
        if (quranVerseLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            quranVerseLabel.setFont(new Font("Segoe UI", Font.BOLD, 30));
        }
        quranVerseLabel.setForeground(new Color(250, 225, 135));
        versePanel.add(quranVerseLabel, BorderLayout.CENTER);

        // Regroupement supérieur
        JPanel upperContainer = new JPanel();
        upperContainer.setLayout(new BoxLayout(upperContainer, BoxLayout.Y_AXIS));
        upperContainer.setOpaque(false);
        upperContainer.add(topBar);
        upperContainer.add(Box.createVerticalStrut(8));
        upperContainer.add(heroSection);
        upperContainer.add(Box.createVerticalStrut(6));
        upperContainer.add(versePanel);
        upperContainer.add(Box.createVerticalStrut(8));

        add(upperContainer, BorderLayout.NORTH);

        // ================= 4. ZONE BASSE : LES 5 ARCHES DE PRIÈRES =================
        cardsGridContainer = new JPanel(new GridLayout(1, 5, 20, 0));
        cardsGridContainer.setOpaque(false);

        for (String prayerName : DailyPrayerTimes.FIVE_PRAYERS_RTL) {
            LocalTime t = (initialTimes != null) ? initialTimes.getTime(prayerName) : null;
            int iqamaMin = configManager.getIqamaMinutes(prayerName);
            PrayerCardPanel card = new PrayerCardPanel(prayerName, t, iqamaMin);
            cardMap.put(prayerName.toLowerCase(), card);
            cardsGridContainer.add(card);
        }

        add(cardsGridContainer, BorderLayout.CENTER);

        // ================= 5. PIED DE PAGE : BANDEAU DU HADITH =================
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);
        bottomBar.setBorder(new EmptyBorder(6, 0, 4, 0));

        initHadithList(configManager.getAnnouncementText());

        hadithTickerLabel = new JLabel(getCurrentHadith(), SwingConstants.CENTER);
        hadithTickerLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 24));
        if (hadithTickerLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            hadithTickerLabel.setFont(new Font("Segoe UI", Font.BOLD, 19));
        }
        hadithTickerLabel.setForeground(WHITE_GLOW);

        bottomBar.add(hadithTickerLabel, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);

        // Timers
        Timer uiTimer = new Timer(500, e -> updateClockAndWidgets());
        uiTimer.start();

        Timer hadithTimer = new Timer(30_000, e -> rotateHadith());
        hadithTimer.start();
    }

    public void setOnMenuClickListener(Runnable listener) {
        this.onMenuClick = listener;
    }

    private JButton createHamburgerButton() {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? GOLD_TEXT : WHITE_GLOW);

                int w = getWidth();
                int barH = 3;
                int barW = w - 6;
                g2.fillRoundRect(3, 4, barW, barH, 2, 2);
                g2.fillRoundRect(3, 11, barW, barH, 2, 2);
                g2.fillRoundRect(3, 18, barW, barH, 2, 2);
                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(28, 26));
        btn.setMaximumSize(new Dimension(28, 26));
        btn.setFocusable(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setToolTipText(I18n.isFrench() ? "Paramètres d'administration (F12)" : "إعدادات الإدارة والتحكم (F12)");
        btn.addActionListener(e -> {
            if (onMenuClick != null) onMenuClick.run();
        });
        return btn;
    }

    private JPanel createMoroccoFlagBadge() {
        return new JPanel() {
            {
                setPreferredSize(new Dimension(28, 18));
                setMaximumSize(new Dimension(28, 18));
                setOpaque(false);
                setToolTipText("المملكة المغربية • Royaume du Maroc");
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                // Fond rouge officiel du drapeau marocain (#C1272D)
                g2.setColor(new Color(193, 39, 45));
                g2.fillRoundRect(0, 0, w, h, 3, 3);

                // Bordure fine
                g2.setColor(new Color(255, 255, 255, 60));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 3, 3);

                // Étoile verte à cinq branches (الخاتم السليماني)
                float cx = w / 2.0f;
                float cy = h / 2.0f;
                float rOuter = Math.min(w, h) * 0.40f;
                float rInner = rOuter * 0.382f;

                Path2D.Float star = new Path2D.Float();
                for (int i = 0; i < 10; i++) {
                    double angle = -Math.PI / 2.0 + i * Math.PI / 5.0;
                    float r = (i % 2 == 0) ? rOuter : rInner;
                    float x = (float) (cx + r * Math.cos(angle));
                    float y = (float) (cy + r * Math.sin(angle));
                    if (i == 0) star.moveTo(x, y);
                    else star.lineTo(x, y);
                }
                star.closePath();

                g2.setColor(new Color(0, 98, 51));
                g2.fill(star);

                // Lignes fines du pentagramme
                g2.setStroke(new BasicStroke(0.9f));
                g2.setColor(new Color(15, 130, 60));
                for (int i = 0; i < 5; i++) {
                    double a1 = -Math.PI / 2.0 + i * 2.0 * Math.PI / 5.0;
                    double a2 = -Math.PI / 2.0 + ((i + 2) % 5) * 2.0 * Math.PI / 5.0;
                    g2.drawLine((int) (cx + rOuter * Math.cos(a1)), (int) (cy + rOuter * Math.sin(a1)),
                            (int) (cx + rOuter * Math.cos(a2)), (int) (cy + rOuter * Math.sin(a2)));
                }

                g2.dispose();
            }
        };
    }

    private JPanel createPalestineFlagBadge() {
        return new JPanel() {
            {
                setPreferredSize(new Dimension(28, 18));
                setMaximumSize(new Dimension(28, 18));
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int stripeH = h / 3;

                // Noir (Haut)
                g2.setColor(Color.BLACK);
                g2.fillRect(0, 0, w, stripeH);

                // Blanc (Milieu)
                g2.setColor(Color.WHITE);
                g2.fillRect(0, stripeH, w, stripeH);

                // Vert (Bas)
                g2.setColor(new Color(0, 122, 61));
                g2.fillRect(0, stripeH * 2, w, h - stripeH * 2);

                // Triangle Rouge à gauche
                Path2D.Float triangle = new Path2D.Float();
                triangle.moveTo(0, 0);
                triangle.lineTo(w * 0.45f, h / 2.0f);
                triangle.lineTo(0, h);
                triangle.closePath();
                g2.setColor(new Color(238, 42, 53));
                g2.fill(triangle);

                g2.setColor(new Color(255, 255, 255, 60));
                g2.drawRect(0, 0, w - 1, h - 1);

                g2.dispose();
            }
        };
    }

    private JPanel createVectorWeatherIcon() {
        return new JPanel() {
            {
                setPreferredSize(new Dimension(24, 20));
                setMaximumSize(new Dimension(24, 20));
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Soleil
                g2.setColor(new Color(255, 205, 50));
                g2.fillOval(4, 2, 11, 11);

                // Nuage
                g2.setColor(new Color(255, 255, 255, 230));
                g2.fillOval(2, 8, 10, 9);
                g2.fillOval(7, 6, 12, 11);
                g2.fillOval(13, 9, 9, 8);
                g2.fillRect(5, 12, 14, 5);

                g2.dispose();
            }
        };
    }

    private JPanel createMosqueEmblemWidget() {
        return new JPanel() {
            {
                setPreferredSize(new Dimension(150, 150));
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int size = Math.min(w, h) - 10;
                int x = (w - size) / 2;
                int y = (h - size) / 2;

                g2.setColor(new Color(255, 255, 255, 35));
                g2.setStroke(new BasicStroke(4.0f));
                g2.drawOval(x, y, size, size);

                g2.setColor(new Color(255, 255, 255, 70));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(x + 5, y + 5, size - 10, size - 10);

                g2.setColor(new Color(255, 255, 255, 12));
                g2.fillOval(x + 5, y + 5, size - 10, size - 10);

                double moonR = size * 0.36;
                double moonX = x + size * 0.20;
                double moonY = y + size * 0.14;

                Area moonArea = new Area(new Ellipse2D.Double(moonX, moonY, moonR * 2, moonR * 2));
                Area subArea = new Area(new Ellipse2D.Double(moonX + moonR * 0.42, moonY - moonR * 0.05, moonR * 1.8, moonR * 1.8));
                moonArea.subtract(subArea);

                g2.setColor(new Color(255, 255, 255, 220));
                g2.fill(moonArea);

                int domeW = (int) (size * 0.32);
                int domeH = (int) (size * 0.28);
                int domeX = (int) (x + size * 0.44);
                int domeY = (int) (y + size * 0.48);

                g2.setColor(new Color(255, 255, 255, 190));
                g2.fillArc(domeX, domeY, domeW, domeH * 2, 0, 180);

                int minX = (int) (x + size * 0.72);
                int minY = (int) (y + size * 0.36);
                g2.fillRect(minX, minY, (int) (size * 0.06), (int) (size * 0.36));

                Path2D.Float spire = new Path2D.Float();
                spire.moveTo(minX, minY);
                spire.lineTo(minX + size * 0.03f, minY - size * 0.08f);
                spire.lineTo(minX + size * 0.06f, minY);
                spire.closePath();
                g2.fill(spire);

                g2.dispose();
            }
        };
    }

    private JPanel createCountdownCircleWidget() {
        countdownTimeLabel.setFont(new Font("Segoe UI", Font.BOLD, 46));
        countdownTimeLabel.setForeground(WHITE_GLOW);

        countdownTargetLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 19));
        if (countdownTargetLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            countdownTargetLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        }
        countdownTargetLabel.setForeground(GOLD_TEXT);

        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int size = Math.min(w, h) - 10;
                int x = (w - size) / 2;
                int y = (h - size) / 2;

                g2.setColor(new Color(245, 215, 110, 85));
                g2.setStroke(new BasicStroke(4.0f));
                g2.drawOval(x, y, size, size);

                g2.setColor(new Color(245, 215, 110, 160));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(x + 5, y + 5, size - 10, size - 10);

                g2.setColor(new Color(255, 255, 255, 14));
                g2.fillOval(x + 5, y + 5, size - 10, size - 10);

                g2.dispose();
            }
        };

        panel.setPreferredSize(new Dimension(150, 150));
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.add(Box.createVerticalGlue());
        countdownTimeLabel.setAlignmentX(0.5f);
        panel.add(countdownTimeLabel);
        countdownTargetLabel.setAlignmentX(0.5f);
        panel.add(countdownTargetLabel);
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    private void updateClockAndWidgets() {
        LocalTime now = LocalTime.now();

        DateTimeFormatter clockFmt = configManager.isClock24h() ? CLOCK_24_FMT : CLOCK_12_FMT;
        clockHourMinLabel.setText(now.format(clockFmt));
        clockSecondsLabel.setText(now.format(SEC_FMT));
        clockAmPmLabel.setText(TimeCheckService.getAmPmLabel(now));

        TimeCheckService.NextEventInfo ev = timeCheckService.getNextEvent(now);
        long remainingSec = Math.max(0, ev.remainingSeconds());
        long hours = remainingSec / 3600;
        long mins = (remainingSec % 3600) / 60;
        countdownTimeLabel.setText(String.format("%d:%02d", hours, mins));
        countdownTargetLabel.setText(ev.arabicLabel());

        dateLineLabel.setText(timeCheckService.getFormattedDateLine());
    }

    private void initHadithList(String rawText) {
        hadithList.clear();
        if (rawText != null && !rawText.trim().isEmpty()) {
            String[] parts = rawText.split("\\|");
            for (String p : parts) {
                String trimmed = p.trim();
                if (!trimmed.isEmpty()) {
                    hadithList.add(trimmed);
                }
            }
        }
        if (hadithList.isEmpty()) {
            hadithList.add("قال ﷺ : ما ملأ ابن آدم وعاءً شرًا من بطنه");
            hadithList.add("قال ﷺ : الصلاة عماد الدين من أقامها فقد أقام الدين");
            hadithList.add("قال ﷺ : أرحنا بها يا بلال");
        }
    }

    private String getCurrentHadith() {
        if (hadithList.isEmpty()) return "";
        return hadithList.get(hadithIndex % hadithList.size());
    }

    private void rotateHadith() {
        if (hadithList.isEmpty()) return;
        hadithIndex = (hadithIndex + 1) % hadithList.size();
        hadithTickerLabel.setText(getCurrentHadith());
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, h, BG_BOTTOM));
        g2.fillRect(0, 0, w, h);

        drawIslamicArabesqueTrellis(g2, w, h);

        g2.dispose();
    }

    private void drawIslamicArabesqueTrellis(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(255, 215, 120, 10));
        g2.setStroke(new BasicStroke(1.2f));

        int step = 90;
        for (int x = -step; x < w + step; x += step) {
            for (int y = -step; y < h + step; y += step) {
                int cx = x + step / 2;
                int cy = y + step / 2;
                int r = step / 3;

                g2.drawRect(cx - r, cy - r, r * 2, r * 2);

                Path2D.Float rotSquare = new Path2D.Float();
                float diag = (float) (r * 1.35);
                rotSquare.moveTo(cx, cy - diag);
                rotSquare.lineTo(cx + diag, cy);
                rotSquare.lineTo(cx, cy + diag);
                rotSquare.lineTo(cx - diag, cy);
                rotSquare.closePath();
                g2.draw(rotSquare);

                g2.drawLine(cx, cy - r, cx, cy - step / 2);
                g2.drawLine(cx, cy + r, cx, cy + step / 2);
                g2.drawLine(cx - r, cy, cx - step / 2, cy);
                g2.drawLine(cx + r, cy, cx + step / 2, cy);
            }
        }
    }

    public void highlightNextPrayer(String nextPrayerName) {
        if (nextPrayerName == null) return;
        String normalized = nextPrayerName.trim().toLowerCase();
        for (Map.Entry<String, PrayerCardPanel> entry : cardMap.entrySet()) {
            boolean isNext = entry.getKey().equalsIgnoreCase(normalized);
            entry.getValue().setHighlighted(isNext);
        }
    }

    public void updatePrayerTimes(DailyPrayerTimes times) {
        if (times == null) return;
        for (String prayerName : DailyPrayerTimes.MANDATORY_NAMES) {
            PrayerCardPanel card = cardMap.get(prayerName.toLowerCase());
            if (card != null) {
                card.setPrayerTime(times.getTime(prayerName));
                card.setIqamaMinutes(configManager.getIqamaMinutes(prayerName));
            }
        }

        String shuruqPrefix = I18n.isFrench() ? "Shuruq " : "الشروق ";
        String duhaPrefix = I18n.isFrench() ? "Duha " : "الضحى ";
        shuruqTimeLabel.setText(shuruqPrefix + times.getChourouq().format(TIME_SIMPLE_FMT));
        duhaTimeLabel.setText(duhaPrefix + times.getDuha(configManager.getDuhaOffset()).format(TIME_SIMPLE_FMT));
    }

    public void reloadUI(ConfigManager config, DailyPrayerTimes times) {
        mosqueNameLabel.setText(config.getMosqueName());
        quranVerseLabel.setText(config.getQuranVerse());
        weatherTempLabel.setText(config.getWeatherTemp());
        weatherMinMaxLabel.setText("  " + config.getWeatherMinMax());
        initHadithList(config.getAnnouncementText());
        hadithTickerLabel.setText(getCurrentHadith());

        updatePrayerTimes(times);
        revalidate();
        repaint();
    }
}
