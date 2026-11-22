package com.tawkit.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * Bandeau d'annonces de la mosquée / hadiths avec rotation automatique toutes les 30 secondes.
 * Géré par le Membre 2.
 */
public class AnnouncementTicker extends JPanel {

    private final List<String> announcements = new ArrayList<>();
    private int currentIndex = 0;
    private final JLabel label;
    private final Timer rotationTimer;

    private static final Color BG_BANNER = new Color(15, 23, 42, 220);
    private static final Color BORDER_COLOR = new Color(212, 175, 55, 140);
    private static final Color TEXT_COLOR = new Color(241, 245, 249);

    public AnnouncementTicker(String initialText) {
        setLayout(new BorderLayout());
        setOpaque(false);
        setPreferredSize(new Dimension(800, 60));
        setMinimumSize(new Dimension(400, 50));

        label = new JLabel("", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 22));
        label.setForeground(TEXT_COLOR);
        add(label, BorderLayout.CENTER);

        setAnnouncementText(initialText);

        // Rotation toutes les 30 secondes
        rotationTimer = new Timer(30_000, e -> nextAnnouncement());
        rotationTimer.start();
    }

    public synchronized void setAnnouncementText(String rawText) {
        announcements.clear();
        if (rawText != null && !rawText.trim().isEmpty()) {
            String[] parts = rawText.split("\\|");
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    announcements.add(trimmed);
                }
            }
        }

        if (announcements.isEmpty()) {
            announcements.add("Bienvenue à la mosquée | Qu'Allah accepte vos prières");
        }

        currentIndex = 0;
        updateLabel();
    }

    public synchronized void nextAnnouncement() {
        if (announcements.isEmpty()) return;
        currentIndex = (currentIndex + 1) % announcements.size();
        updateLabel();
    }

    private void updateLabel() {
        if (!announcements.isEmpty()) {
            label.setText("📢  " + announcements.get(currentIndex));
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int margin = 4;
        int w = getWidth() - 2 * margin;
        int h = getHeight() - 2 * margin;

        RoundRectangle2D rect = new RoundRectangle2D.Float(margin, margin, w, h, 20, 20);

        // Fond sombre
        g2.setColor(BG_BANNER);
        g2.fill(rect);

        // Bordure dorée sobre
        g2.setColor(BORDER_COLOR);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(rect);

        g2.dispose();
    }

    public void stop() {
        if (rotationTimer != null) {
            rotationTimer.stop();
        }
    }
}
