package com.tawkit.view;

import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.I18n;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JPanel;

/**
 * Carte de prière en forme d'arche / dôme islamique (Mihrab)
 * conforme à la charte visuelle de l'écran de mosquée et bilingue.
 * Géré par le Membre 2.
 */
public class PrayerCardPanel extends JPanel {

    private final String prayerName;
    private final String arabicName;
    private LocalTime prayerTime;
    private int iqamaMinutes = 10;
    private boolean isHighlighted = false;

    // Palette Rouge Impérial & Or Islamique
    private static final Color BG_ARCH_NORMAL_TOP = new Color(90, 8, 18, 140);
    private static final Color BG_ARCH_NORMAL_BOTTOM = new Color(55, 4, 10, 160);
    private static final Color BORDER_ARCH_NORMAL = new Color(170, 35, 45, 110);

    private static final Color BG_ARCH_HIGHLIGHT_TOP = new Color(135, 16, 28, 220);
    private static final Color BG_ARCH_HIGHLIGHT_BOTTOM = new Color(80, 8, 16, 230);
    private static final Color BORDER_ARCH_HIGHLIGHT = new Color(245, 215, 95); // Or royal
    private static final Color GLOW_HIGHLIGHT = new Color(255, 220, 110, 70);

    private static final Color COLOR_IQAMA = new Color(240, 225, 180);
    private static final Color COLOR_ARABIC_NAME = new Color(255, 248, 235);
    private static final Color COLOR_FRENCH_SUB = new Color(230, 205, 140);
    private static final Color COLOR_TIME = Color.WHITE;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("H:mm");

    public PrayerCardPanel(String prayerName, LocalTime prayerTime) {
        this(prayerName, prayerTime, 10);
    }

    public PrayerCardPanel(String prayerName, LocalTime prayerTime, int iqamaMinutes) {
        this.prayerName = prayerName;
        this.arabicName = DailyPrayerTimes.getArabicName(prayerName);
        this.prayerTime = prayerTime;
        this.iqamaMinutes = iqamaMinutes;
        setOpaque(false);
        setPreferredSize(new Dimension(180, 260));
        setMinimumSize(new Dimension(140, 200));
    }

    public void setPrayerTime(LocalTime prayerTime) {
        this.prayerTime = prayerTime;
        repaint();
    }

    public void setIqamaMinutes(int minutes) {
        this.iqamaMinutes = minutes;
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

    public String getArabicName() {
        return arabicName;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        int margin = 8;
        float w = width - 2 * margin;
        float h = height - 2 * margin;
        float x0 = margin;
        float y0 = margin;

        float archHeight = h * 0.36f;
        float apexX = x0 + w / 2.0f;
        float apexY = y0;
        float shoulderY = y0 + archHeight;
        float cornerR = 20f;

        Path2D.Float mihrabPath = new Path2D.Float();
        mihrabPath.moveTo(apexX, apexY);
        mihrabPath.curveTo(apexX + w * 0.28f, y0 + archHeight * 0.12f,
                x0 + w, y0 + archHeight * 0.52f,
                x0 + w, shoulderY);
        mihrabPath.lineTo(x0 + w, y0 + h - cornerR);
        mihrabPath.quadTo(x0 + w, y0 + h, x0 + w - cornerR, y0 + h);
        mihrabPath.lineTo(x0 + cornerR, y0 + h);
        mihrabPath.quadTo(x0, y0 + h, x0, y0 + h - cornerR);
        mihrabPath.lineTo(x0, shoulderY);
        mihrabPath.curveTo(x0, y0 + archHeight * 0.52f,
                apexX - w * 0.28f, y0 + archHeight * 0.12f,
                apexX, apexY);
        mihrabPath.closePath();

        // Fond
        Color topColor = isHighlighted ? BG_ARCH_HIGHLIGHT_TOP : BG_ARCH_NORMAL_TOP;
        Color bottomColor = isHighlighted ? BG_ARCH_HIGHLIGHT_BOTTOM : BG_ARCH_NORMAL_BOTTOM;
        g2.setPaint(new GradientPaint(0, y0, topColor, 0, y0 + h, bottomColor));
        g2.fill(mihrabPath);

        // Bordure
        if (isHighlighted) {
            g2.setColor(GLOW_HIGHLIGHT);
            g2.setStroke(new BasicStroke(8.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(mihrabPath);

            g2.setColor(BORDER_ARCH_HIGHLIGHT);
            g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(mihrabPath);
        } else {
            g2.setColor(BORDER_ARCH_NORMAL);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(mihrabPath);
        }

        // 1. Décompte d'Iqama au sommet (ex: 10')
        String iqamaText = iqamaMinutes + "'";
        g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
        g2.setColor(isHighlighted ? new Color(255, 235, 140) : COLOR_IQAMA);
        FontMetrics fmIqama = g2.getFontMetrics();
        int iqamaX = (int) (apexX - fmIqama.stringWidth(iqamaText) / 2.0f);
        int iqamaY = (int) (y0 + 38);
        g2.drawString(iqamaText, iqamaX, iqamaY);

        // 2. Nom en Arabe au centre de l'arche
        g2.setFont(new Font("Traditional Arabic", Font.BOLD, 33));
        if (g2.getFont().getName().equalsIgnoreCase("Dialog")) {
            g2.setFont(new Font("Segoe UI", Font.BOLD, 26));
        }
        g2.setColor(COLOR_ARABIC_NAME);
        FontMetrics fmArabic = g2.getFontMetrics();
        int arabicX = (int) (apexX - fmArabic.stringWidth(arabicName) / 2.0f);
        int arabicY = (int) (y0 + archHeight + 8);
        g2.drawString(arabicName, arabicX, arabicY);

        // Sous-titre en Français (bilinguisme élégant)
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.setColor(COLOR_FRENCH_SUB);
        FontMetrics fmFr = g2.getFontMetrics();
        int frX = (int) (apexX - fmFr.stringWidth(prayerName.toUpperCase()) / 2.0f);
        g2.drawString(prayerName.toUpperCase(), frX, arabicY + 16);

        // 3. Horaire en grand au bas
        String timeStr = (prayerTime != null) ? prayerTime.format(TIME_FMT) : "--:--";
        g2.setFont(new Font("Segoe UI", Font.BOLD, 52));
        g2.setColor(COLOR_TIME);
        FontMetrics fmTime = g2.getFontMetrics();
        int timeX = (int) (apexX - fmTime.stringWidth(timeStr) / 2.0f);
        int timeY = (int) (y0 + h - 20);
        g2.drawString(timeStr, timeX, timeY);

        g2.dispose();
    }
}
