package com.tawkit.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * Le bandeau en bas de l'écran : il affiche une annonce ou un hadith,
 * puis passe automatiquement à la suivante toutes les 30 secondes.
 *
 * Le texte des annonces est une seule chaîne où les annonces sont séparées par "|".
 * Exemple :  "Hadith numéro 1 | Hadith numéro 2 | Annonce 3"
 */
public class AnnouncementTicker extends JPanel {

    private final List<String> announcements = new ArrayList<>(); // la liste des annonces
    private int currentIndex = 0;                                 // l'annonce affichée en ce moment
    private final JLabel label;

    public AnnouncementTicker(String initialText) {
        setLayout(new BorderLayout());
        setOpaque(false);

        label = new JLabel("", SwingConstants.CENTER);
        label.setFont(Polices.arabe(Font.BOLD, 24));
        label.setForeground(Color.WHITE);
        add(label, BorderLayout.CENTER);

        setAnnouncementText(initialText);

        // Toutes les 30 secondes (30 000 ms), on passe à l'annonce suivante
        Timer minuteur = new Timer(30_000, e -> nextAnnouncement());
        minuteur.start();
    }

    /**
     * Remplace les annonces : on découpe le texte à chaque "|".
     */
    public void setAnnouncementText(String rawText) {
        announcements.clear();

        if (rawText != null) {
            for (String morceau : rawText.split("\\|")) {
                String annonce = morceau.trim();
                if (!annonce.isEmpty()) {
                    announcements.add(annonce);
                }
            }
        }

        // Si l'administrateur n'a rien écrit, on affiche des hadiths par défaut
        if (announcements.isEmpty()) {
            announcements.add("قال ﷺ : ما ملأ ابن آدم وعاءً شرًا من بطنه");
            announcements.add("قال ﷺ : الصلاة عماد الدين من أقامها فقد أقام الدين");
            announcements.add("قال ﷺ : أرحنا بها يا بلال");
        }

        currentIndex = 0;
        label.setText(announcements.get(0));
    }

    /**
     * Affiche l'annonce suivante (et revient à la première après la dernière).
     */
    public void nextAnnouncement() {
        currentIndex = (currentIndex + 1) % announcements.size();
        label.setText(announcements.get(currentIndex));
    }
}
