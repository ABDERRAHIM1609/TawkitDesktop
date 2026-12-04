package com.tawkit.view;

import com.tawkit.model.DailyPrayerTimes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JPanel;

/**
 * Une carte de prière en forme d'arche (mihrab) : elle affiche
 * le temps d'Iqama en haut, le nom de la prière au milieu et l'heure en bas.
 * La carte de la prochaine prière est mise en valeur par un contour doré.
 */
public class PrayerCardPanel extends JPanel {

    private final String prayerName;   // ex : "Dohr"
    private final String arabicName;   // ex : "الظهر"
    private LocalTime prayerTime;
    private int iqamaMinutes;
    private boolean isHighlighted = false;

    // Couleurs d'une carte normale
    private static final Color FOND_HAUT = new Color(90, 8, 18, 140);
    private static final Color FOND_BAS = new Color(55, 4, 10, 160);
    private static final Color CONTOUR = new Color(170, 35, 45, 110);

    // Couleurs de la carte mise en valeur (prochaine prière)
    private static final Color FOND_HAUT_VEDETTE = new Color(135, 16, 28, 220);
    private static final Color FOND_BAS_VEDETTE = new Color(80, 8, 16, 230);
    private static final Color CONTOUR_VEDETTE = new Color(245, 215, 95);
    private static final Color LUEUR_VEDETTE = new Color(255, 220, 110, 70);

    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("H:mm");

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
        if (isHighlighted != isNext) {
            isHighlighted = isNext;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int marge = 8;
        float x0 = marge;
        float y0 = marge;
        float largeur = getWidth() - 2 * marge;
        float hauteur = getHeight() - 2 * marge;
        float hauteurArche = hauteur * 0.36f; // la partie arrondie en haut = 36 % de la carte
        float milieuX = x0 + largeur / 2.0f;

        Path2D.Float arche = creerForme(x0, y0, largeur, hauteur, hauteurArche);
        dessinerFond(g2, arche, y0, hauteur);

        // 1. Temps d'Iqama au sommet (ex : 10')
        g2.setFont(Polices.texte(Font.BOLD, 22));
        g2.setColor(isHighlighted ? new Color(255, 235, 140) : new Color(240, 225, 180));
        PanneauDessin.ecrireCentre(g2, iqamaMinutes + "'", milieuX, y0 + 38);

        // 2. Nom arabe au milieu de l'arche, avec le nom latin dessous
        float yNom = y0 + hauteurArche + 8;
        g2.setFont(Polices.arabe(Font.BOLD, 33));
        g2.setColor(new Color(255, 248, 235));
        PanneauDessin.ecrireCentre(g2, arabicName, milieuX, yNom);

        g2.setFont(Polices.texte(Font.BOLD, 13));
        g2.setColor(new Color(230, 205, 140));
        PanneauDessin.ecrireCentre(g2, prayerName.toUpperCase(), milieuX, yNom + 16);

        // 3. Heure de la prière en grand, en bas
        String heure = (prayerTime != null) ? prayerTime.format(FORMAT_HEURE) : "--:--";
        g2.setFont(Polices.texte(Font.BOLD, 52));
        g2.setColor(Color.WHITE);
        PanneauDessin.ecrireCentre(g2, heure, milieuX, y0 + hauteur - 20);

        g2.dispose();
    }

    /**
     * La forme de l'arche : un haut arrondi en pointe, deux côtés droits, deux coins bas arrondis.
     */
    private Path2D.Float creerForme(float x0, float y0, float w, float h, float hauteurArche) {
        float milieuX = x0 + w / 2.0f;
        float epaulesY = y0 + hauteurArche; // là où l'arrondi rejoint les côtés droits
        float rayonCoin = 20f;

        Path2D.Float forme = new Path2D.Float();
        forme.moveTo(milieuX, y0);                                   // sommet de l'arche
        forme.curveTo(milieuX + w * 0.28f, y0 + hauteurArche * 0.12f,
                x0 + w, y0 + hauteurArche * 0.52f,
                x0 + w, epaulesY);                                   // courbe côté droit
        forme.lineTo(x0 + w, y0 + h - rayonCoin);                    // côté droit
        forme.quadTo(x0 + w, y0 + h, x0 + w - rayonCoin, y0 + h);    // coin bas droit
        forme.lineTo(x0 + rayonCoin, y0 + h);                        // bas
        forme.quadTo(x0, y0 + h, x0, y0 + h - rayonCoin);            // coin bas gauche
        forme.lineTo(x0, epaulesY);                                  // côté gauche
        forme.curveTo(x0, y0 + hauteurArche * 0.52f,
                milieuX - w * 0.28f, y0 + hauteurArche * 0.12f,
                milieuX, y0);                                        // courbe côté gauche
        forme.closePath();
        return forme;
    }

    /**
     * Remplit l'arche (dégradé) et trace son contour (doré avec lueur si mise en valeur).
     */
    private void dessinerFond(Graphics2D g2, Path2D.Float arche, float y0, float hauteur) {
        Color haut = isHighlighted ? FOND_HAUT_VEDETTE : FOND_HAUT;
        Color bas = isHighlighted ? FOND_BAS_VEDETTE : FOND_BAS;
        g2.setPaint(new GradientPaint(0, y0, haut, 0, y0 + hauteur, bas));
        g2.fill(arche);

        if (isHighlighted) {
            g2.setColor(LUEUR_VEDETTE);
            g2.setStroke(new BasicStroke(8.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(arche);

            g2.setColor(CONTOUR_VEDETTE);
            g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(arche);
        } else {
            g2.setColor(CONTOUR);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(arche);
        }
    }
}
