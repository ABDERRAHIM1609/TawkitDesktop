package com.tawkit.view;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.DailyPrayerTimes;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Tableau de bord principal affiché en plein écran sur les téléviseurs de la mosquée.
 * Géré par le Membre 2.
 */
public class DashboardPanel extends JPanel {

    private final JLabel mosqueNameLabel;
    private final JLabel clockLabel;
    private final JLabel gregorianDateLabel;
    private final JLabel hijriDateLabel;

    private final AnnouncementTicker announcementTicker;
    private final JPanel prayerCardsContainer;
    private final Map<String, PrayerCardPanel> cardMap = new LinkedHashMap<>();

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Palette de couleurs premium
    private static final Color BG_DARK = new Color(11, 19, 43); // Bleu nuit profond
    private static final Color TEXT_GOLD = new Color(212, 175, 55); // Or
    private static final Color TEXT_LIGHT = new Color(240, 244, 248); // Blanc doux
    private static final Color TEXT_SUB = new Color(160, 174, 192); // Gris clair

    public DashboardPanel(ConfigManager configManager, DailyPrayerTimes initialTimes,
                          String gregorianDate, String hijriDate) {
        setLayout(new BorderLayout(0, 15));
        setBackground(BG_DARK);
        setBorder(new EmptyBorder(25, 35, 25, 35));

        // ================= ZONE HAUTE =================
        JPanel topPanel = new JPanel(new BorderLayout(20, 0));
        topPanel.setOpaque(false);

        // Partie gauche : Nom de la mosquée + Dates
        JPanel titleAndDatesPanel = new JPanel();
        titleAndDatesPanel.setLayout(new BoxLayout(titleAndDatesPanel, BoxLayout.Y_AXIS));
        titleAndDatesPanel.setOpaque(false);

        mosqueNameLabel = new JLabel(configManager.getMosqueName());
        mosqueNameLabel.setFont(new Font("Segoe UI", Font.BOLD, 36));
        mosqueNameLabel.setForeground(TEXT_GOLD);

        JPanel datesPanel = new JPanel();
        datesPanel.setLayout(new BoxLayout(datesPanel, BoxLayout.X_AXIS));
        datesPanel.setOpaque(false);

        gregorianDateLabel = new JLabel(gregorianDate != null ? gregorianDate : "");
        gregorianDateLabel.setFont(new Font("Segoe UI", Font.PLAIN, 19));
        gregorianDateLabel.setForeground(TEXT_LIGHT);

        JLabel separatorLabel = new JLabel("  •  ");
        separatorLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        separatorLabel.setForeground(TEXT_GOLD);

        hijriDateLabel = new JLabel(hijriDate != null ? hijriDate : "");
        hijriDateLabel.setFont(new Font("Segoe UI", Font.BOLD, 19));
        hijriDateLabel.setForeground(TEXT_GOLD);

        datesPanel.add(gregorianDateLabel);
        datesPanel.add(separatorLabel);
        datesPanel.add(hijriDateLabel);

        titleAndDatesPanel.add(mosqueNameLabel);
        titleAndDatesPanel.add(Box.createVerticalStrut(8));
        titleAndDatesPanel.add(datesPanel);

        // Partie droite : Horloge numérique géante
        JPanel clockPanel = new JPanel(new BorderLayout());
        clockPanel.setOpaque(false);
        clockLabel = new JLabel(LocalTime.now().format(CLOCK_FMT), SwingConstants.RIGHT);
        clockLabel.setFont(new Font("Segoe UI", Font.BOLD, 68));
        clockLabel.setForeground(TEXT_LIGHT);
        clockPanel.add(clockLabel, BorderLayout.CENTER);

        topPanel.add(titleAndDatesPanel, BorderLayout.WEST);
        topPanel.add(clockPanel, BorderLayout.EAST);

        // ================= ZONE CENTRALE (ANNONCES) =================
        announcementTicker = new AnnouncementTicker(configManager.getAnnouncementText());

        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setOpaque(false);
        centerContainer.add(topPanel, BorderLayout.NORTH);
        centerContainer.add(Box.createVerticalStrut(15), BorderLayout.CENTER);
        centerContainer.add(announcementTicker, BorderLayout.SOUTH);

        add(centerContainer, BorderLayout.NORTH);

        // ================= ZONE BASSE (6 CARTES DE PRIÈRES) =================
        // Grille GridLayout(1, 6, 15, 0) strictement selon le cahier des charges
        prayerCardsContainer = new JPanel(new GridLayout(1, 6, 15, 0));
        prayerCardsContainer.setOpaque(false);

        for (String prayerName : DailyPrayerTimes.ALL_NAMES) {
            LocalTime t = (initialTimes != null) ? initialTimes.getTime(prayerName) : null;
            PrayerCardPanel card = new PrayerCardPanel(prayerName, t);
            cardMap.put(prayerName.toLowerCase(), card);
            prayerCardsContainer.add(card);
        }

        add(prayerCardsContainer, BorderLayout.CENTER);

        // Timer de mise à jour de l'horloge
        Timer clockTimer = new Timer(500, e -> updateClock());
        clockTimer.start();
    }

    private void updateClock() {
        clockLabel.setText(LocalTime.now().format(CLOCK_FMT));
    }

    /**
     * Met à jour la surbrillance de la prochaine prière.
     */
    public void highlightNextPrayer(String nextPrayerName) {
        if (nextPrayerName == null) return;
        String normalized = nextPrayerName.trim().toLowerCase();
        for (Map.Entry<String, PrayerCardPanel> entry : cardMap.entrySet()) {
            boolean isNext = entry.getKey().equalsIgnoreCase(normalized);
            entry.getValue().setHighlighted(isNext);
        }
    }

    /**
     * Met à jour les horaires des 6 cartes.
     */
    public void updatePrayerTimes(DailyPrayerTimes times) {
        if (times == null) return;
        for (String prayerName : DailyPrayerTimes.ALL_NAMES) {
            PrayerCardPanel card = cardMap.get(prayerName.toLowerCase());
            if (card != null) {
                card.setPrayerTime(times.getTime(prayerName));
            }
        }
    }

    /**
     * Met à jour les dates affichées.
     */
    public void updateDates(String gregorianDate, String hijriDate) {
        if (gregorianDate != null) gregorianDateLabel.setText(gregorianDate);
        if (hijriDate != null) hijriDateLabel.setText(hijriDate);
    }

    /**
     * Rafraîchissement complet à chaud suite à une sauvegarde Admin.
     */
    public void reloadUI(ConfigManager config, DailyPrayerTimes times, String gregorianDate, String hijriDate) {
        mosqueNameLabel.setText(config.getMosqueName());
        announcementTicker.setAnnouncementText(config.getAnnouncementText());
        updateDates(gregorianDate, hijriDate);
        updatePrayerTimes(times);
        revalidate();
        repaint();
    }

    public AnnouncementTicker getAnnouncementTicker() {
        return announcementTicker;
    }
}
