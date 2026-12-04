package com.tawkit.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import javax.swing.JPanel;

/**
 * Un petit panneau qui sait dessiner un motif (drapeau, icône météo, mosquée, cercle doré).
 * On choisit le motif à la création :  new PanneauDessin(PanneauDessin.Dessin.METEO, 24, 20)
 *
 * Le dessin se fait avec Graphics2D : on choisit une couleur (setColor) puis on remplit
 * une forme (fillRect, fillOval...) ou on trace son contour (drawOval, drawLine...).
 */
public class PanneauDessin extends JPanel {

    public enum Dessin {
        DRAPEAU_MAROC,
        DRAPEAU_PALESTINE,
        METEO,
        MOSQUEE,
        CERCLE_DORE
    }

    private final Dessin dessin;

    public PanneauDessin(Dessin dessin, int largeur, int hauteur) {
        this.dessin = dessin;
        setOpaque(false); // fond transparent
        setPreferredSize(new Dimension(largeur, hauteur));
        setMaximumSize(new Dimension(largeur, hauteur));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // traits lisses

        switch (dessin) {
            case DRAPEAU_MAROC:
                dessinerDrapeauMaroc(g2);
                break;
            case DRAPEAU_PALESTINE:
                dessinerDrapeauPalestine(g2);
                break;
            case METEO:
                dessinerMeteo(g2);
                break;
            case MOSQUEE:
                dessinerMosquee(g2);
                break;
            case CERCLE_DORE:
                dessinerCercleDore(g2);
                break;
        }
        g2.dispose();
    }

    // ================= Drapeau du Maroc : fond rouge + étoile verte à 5 branches =================
    private void dessinerDrapeauMaroc(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();

        g2.setColor(new Color(193, 39, 45));
        g2.fillRoundRect(0, 0, w, h, 3, 3);
        g2.setColor(new Color(255, 255, 255, 60));
        g2.drawRoundRect(0, 0, w - 1, h - 1, 3, 3);

        // L'étoile : 10 points, un point sur deux sur le grand cercle, l'autre sur le petit cercle
        float cx = w / 2.0f;
        float cy = h / 2.0f;
        float rayonExterieur = Math.min(w, h) * 0.40f;
        float rayonInterieur = rayonExterieur * 0.382f;

        Path2D.Float etoile = new Path2D.Float();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2.0 + i * Math.PI / 5.0;
            float rayon = (i % 2 == 0) ? rayonExterieur : rayonInterieur;
            float x = (float) (cx + rayon * Math.cos(angle));
            float y = (float) (cy + rayon * Math.sin(angle));
            if (i == 0) {
                etoile.moveTo(x, y);
            } else {
                etoile.lineTo(x, y);
            }
        }
        etoile.closePath();

        g2.setColor(new Color(0, 98, 51));
        g2.fill(etoile);

        // Les 5 lignes fines du pentagramme
        g2.setStroke(new BasicStroke(0.9f));
        g2.setColor(new Color(15, 130, 60));
        for (int i = 0; i < 5; i++) {
            double a1 = -Math.PI / 2.0 + i * 2.0 * Math.PI / 5.0;
            double a2 = -Math.PI / 2.0 + ((i + 2) % 5) * 2.0 * Math.PI / 5.0;
            g2.drawLine((int) (cx + rayonExterieur * Math.cos(a1)), (int) (cy + rayonExterieur * Math.sin(a1)),
                    (int) (cx + rayonExterieur * Math.cos(a2)), (int) (cy + rayonExterieur * Math.sin(a2)));
        }
    }

    // ================= Drapeau de la Palestine : 3 bandes + triangle rouge =================
    private void dessinerDrapeauPalestine(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();
        int hauteurBande = h / 3;

        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, w, hauteurBande);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, hauteurBande, w, hauteurBande);
        g2.setColor(new Color(0, 122, 61));
        g2.fillRect(0, hauteurBande * 2, w, h - hauteurBande * 2);

        Path2D.Float triangle = new Path2D.Float();
        triangle.moveTo(0, 0);
        triangle.lineTo(w * 0.45f, h / 2.0f);
        triangle.lineTo(0, h);
        triangle.closePath();
        g2.setColor(new Color(238, 42, 53));
        g2.fill(triangle);

        g2.setColor(new Color(255, 255, 255, 60));
        g2.drawRect(0, 0, w - 1, h - 1);
    }

    // ================= Icône météo : un soleil derrière un nuage =================
    private void dessinerMeteo(Graphics2D g2) {
        g2.setColor(new Color(255, 205, 50)); // soleil
        g2.fillOval(4, 2, 11, 11);

        g2.setColor(new Color(255, 255, 255, 230)); // nuage : 3 ronds + 1 rectangle
        g2.fillOval(2, 8, 10, 9);
        g2.fillOval(7, 6, 12, 11);
        g2.fillOval(13, 9, 9, 8);
        g2.fillRect(5, 12, 14, 5);
    }

    // ================= Emblème : croissant de lune + mosquée dans un cercle =================
    private void dessinerMosquee(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();
        int taille = Math.min(w, h) - 10;
        int x = (w - taille) / 2;
        int y = (h - taille) / 2;

        // Les deux cercles autour et le fond
        g2.setColor(new Color(255, 255, 255, 35));
        g2.setStroke(new BasicStroke(4.0f));
        g2.drawOval(x, y, taille, taille);

        g2.setColor(new Color(255, 255, 255, 70));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(x + 5, y + 5, taille - 10, taille - 10);

        g2.setColor(new Color(255, 255, 255, 12));
        g2.fillOval(x + 5, y + 5, taille - 10, taille - 10);

        // Le croissant = un grand rond auquel on retire un deuxième rond décalé
        double rayonLune = taille * 0.36;
        double luneX = x + taille * 0.20;
        double luneY = y + taille * 0.14;

        Area croissant = new Area(new Ellipse2D.Double(luneX, luneY, rayonLune * 2, rayonLune * 2));
        Area rondRetire = new Area(new Ellipse2D.Double(luneX + rayonLune * 0.42, luneY - rayonLune * 0.05,
                rayonLune * 1.8, rayonLune * 1.8));
        croissant.subtract(rondRetire);

        g2.setColor(new Color(255, 255, 255, 220));
        g2.fill(croissant);

        // Le dôme de la mosquée (un demi-cercle)
        int largeurDome = (int) (taille * 0.32);
        int hauteurDome = (int) (taille * 0.28);
        int domeX = (int) (x + taille * 0.44);
        int domeY = (int) (y + taille * 0.48);

        g2.setColor(new Color(255, 255, 255, 190));
        g2.fillArc(domeX, domeY, largeurDome, hauteurDome * 2, 0, 180);

        // Le minaret (un rectangle) et sa pointe (un triangle)
        int minaretX = (int) (x + taille * 0.72);
        int minaretY = (int) (y + taille * 0.36);
        g2.fillRect(minaretX, minaretY, (int) (taille * 0.06), (int) (taille * 0.36));

        Path2D.Float pointe = new Path2D.Float();
        pointe.moveTo(minaretX, minaretY);
        pointe.lineTo(minaretX + taille * 0.03f, minaretY - taille * 0.08f);
        pointe.lineTo(minaretX + taille * 0.06f, minaretY);
        pointe.closePath();
        g2.fill(pointe);
    }

    // ================= Cercle doré (derrière le compte à rebours) =================
    private void dessinerCercleDore(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();
        int taille = Math.min(w, h) - 10;
        int x = (w - taille) / 2;
        int y = (h - taille) / 2;

        g2.setColor(new Color(245, 215, 110, 85));
        g2.setStroke(new BasicStroke(4.0f));
        g2.drawOval(x, y, taille, taille);

        g2.setColor(new Color(245, 215, 110, 160));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(x + 5, y + 5, taille - 10, taille - 10);

        g2.setColor(new Color(255, 255, 255, 14));
        g2.fillOval(x + 5, y + 5, taille - 10, taille - 10);
    }

    /**
     * Écrit un texte centré horizontalement autour de "milieuX", sur la ligne "y".
     * (Utilisée par plusieurs écrans : on règle d'abord la police et la couleur avec g2.)
     */
    public static void ecrireCentre(Graphics2D g2, String texte, float milieuX, float y) {
        FontMetrics mesure = g2.getFontMetrics();
        int x = (int) (milieuX - mesure.stringWidth(texte) / 2.0f);
        g2.drawString(texte, x, (int) y);
    }

    // ================= Motif islamique en filigrane (fond du tableau de bord) =================
    /**
     * Dessine un quadrillage de carrés et de losanges très discrets sur toute la surface.
     */
    public static void dessinerFondArabesque(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(255, 215, 120, 10));
        g2.setStroke(new BasicStroke(1.2f));

        int pas = 90; // taille d'une case du quadrillage
        for (int x = -pas; x < w + pas; x += pas) {
            for (int y = -pas; y < h + pas; y += pas) {
                int cx = x + pas / 2;
                int cy = y + pas / 2;
                int r = pas / 3;

                g2.drawRect(cx - r, cy - r, r * 2, r * 2); // le carré

                Path2D.Float losange = new Path2D.Float();
                float diagonale = (float) (r * 1.35);
                losange.moveTo(cx, cy - diagonale);
                losange.lineTo(cx + diagonale, cy);
                losange.lineTo(cx, cy + diagonale);
                losange.lineTo(cx - diagonale, cy);
                losange.closePath();
                g2.draw(losange);

                // 4 petits traits qui relient le carré aux cases voisines
                g2.drawLine(cx, cy - r, cx, cy - pas / 2);
                g2.drawLine(cx, cy + r, cx, cy + pas / 2);
                g2.drawLine(cx - r, cy, cx - pas / 2, cy);
                g2.drawLine(cx + r, cy, cx + pas / 2, cy);
            }
        }
    }
}
