package com.tawkit.view;

import com.tawkit.model.DailyPrayerTimes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JPanel;

/**
 * Carte d'affichage d'un horaire de prière aux coins arrondis avec mise en surbrillance.
 * Géré par le Membre 2.
 */
public class PrayerCardPanel extends JPanel {

    private final String prayerName;
    private final String arabicName;
    private LocalTime prayerTime;
    private boolean isHighlighted = false;

    // Couleurs du thème sombre haute lisibilité
    private static final Color BG_NORMAL_TOP = new Color(24, 34, 56);
    private static final Color BG_NORMAL_BOTTOM = new Color(16, 24, 42);
    private static final Color BORDER_NORMAL = new Color(42, 60, 95);

    private static final Color BG_HIGHLIGHT_TOP = new Color(22, 64, 52);
    private static final Color BG_HIGHLIGHT_BOTTOM = new Color(14, 44, 36);
    private static final Color BORDER_HIGHLIGHT = new Color(212, 175, 55); // Or royal
    private static final Color GLOW_HIGHLIGHT = new Color(212, 175, 55, 60);

    private static final Color TEXT_NAME = new Color(200, 210, 230);
    private static final Color TEXT_ARABIC = new Color(212, 175, 55);
    private static final Color TEXT_TIME_NORMAL = Color.WHITE;
    private static final Color TEXT_TIME_HIGHLIGHT = new Color(255, 235, 150);

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public PrayerCardPanel(String prayerName, LocalTime prayerTime) {
        this.prayerName = prayerName;
        this.arabicName = DailyPrayerTimes.getArabicName(prayerName);
        this.prayerTime = prayerTime;
        setOpaque(false);
        setPreferredSize(new Dimension(180, 260));
        setMinimumSize(new Dimension(140, 180));
    }

    public void setPrayerTime(LocalTime prayerTime) {
        this.prayerTime = prayerTime;
        repaint();
    }

    public void setHighlighted(boolean isNext) {
        if (this.isHighlighted != isNext) {
            this.isHighlighted = isNext;
            repaint();
        }
    }

    public boolean isHighlighted() {
        return isHighlighted;
    }

    public String getPrayerName() {
        return prayerName;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        int margin = 6;
        int cardW = width - 2 * margin;
        int cardH = height - 2 * margin;
        int cornerRadius = 24;

        RoundRectangle2D cardShape = new RoundRectangle2D.Float(margin, margin, cardW, cardH, cornerRadius, cornerRadius);

        // Fond dégradé
        Color topColor = isHighlighted ? BG_HIGHLIGHT_TOP : BG_NORMAL_TOP;
        Color bottomColor = isHighlighted ? BG_HIGHLIGHT_BOTTOM : BG_NORMAL_BOTTOM;
        g2.setPaint(new GradientPaint(0, margin, topColor, 0, height - margin, bottomColor));
        g2.fill(cardShape);

        // Bordure & Halo si surbrillance
        if (isHighlighted) {
            // Halo extérieur doux
            g2.setColor(GLOW_HIGHLIGHT);
            g2.setStroke(new BasicStroke(7.0f));
            g2.draw(cardShape);

            // Bordure dorée nette
            g2.setColor(BORDER_HIGHLIGHT);
            g2.setStroke(new BasicStroke(3.0f));
            g2.draw(cardShape);
        } else {
            g2.setColor(BORDER_NORMAL);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(cardShape);
        }

        // Ruban ou badge "PROCHAINE" si mis en valeur
        int yCursor = margin + 28;
        if (isHighlighted) {
            g2.setColor(BORDER_HIGHLIGHT);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            String badge = "★ PROCHAINE PRIÈRE ★";
            FontMetrics bm = g2.getFontMetrics();
            g2.drawString(badge, (width - bm.stringWidth(badge)) / 2, yCursor);
            yCursor += 18;
        } else {
            yCursor += 6;
        }

        // Nom en Arabe
        g2.setFont(new Font("Traditional Arabic", Font.BOLD, 28));
        if (g2.getFont().getName().equalsIgnoreCase("Dialog")) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 26));
        }
        g2.setColor(TEXT_ARABIC);
        FontMetrics fmArabic = g2.getFontMetrics();
        g2.drawString(arabicName, (width - fmArabic.stringWidth(arabicName)) / 2, yCursor + 15);
        yCursor += 44;

        // Nom en Français
        g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
        g2.setColor(TEXT_NAME);
        FontMetrics fmFrench = g2.getFontMetrics();
        g2.drawString(prayerName.toUpperCase(), (width - fmFrench.stringWidth(prayerName.toUpperCase())) / 2, yCursor);
        yCursor += 36;

        // Ligne de séparation fine
        g2.setColor(isHighlighted ? new Color(212, 175, 55, 120) : new Color(255, 255, 255, 30));
        g2.setStroke(new BasicStroke(1.0f));
        g2.drawLine(margin + 25, yCursor, width - margin - 25, yCursor);
        yCursor += 25;

        // Horaires en très grand (haute lisibilité TV)
        String timeStr = (prayerTime != null) ? prayerTime.format(TIME_FMT) : "--:--";
        g2.setFont(new Font("Segoe UI", Font.BOLD, 46));
        g2.setColor(isHighlighted ? TEXT_TIME_HIGHLIGHT : TEXT_TIME_NORMAL);
        FontMetrics fmTime = g2.getFontMetrics();
        int timeX = (width - fmTime.stringWidth(timeStr)) / 2;
        int timeY = yCursor + fmTime.getAscent() / 2 + 10;
        g2.drawString(timeStr, timeX, timeY);

        g2.dispose();
    }
}
