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
 * Le bandeau en bas de l'écran : il affiche une invocation (Dua), un hadith ou une annonce,
 * puis passe automatiquement à la suivante selon la durée choisie dans l'administration (10 s par défaut).
 *
 * Le texte est une seule chaîne où les éléments sont séparés par "|".
 */
public class AnnouncementTicker extends JPanel {

    private final List<String> announcements = new ArrayList<>();
    private int currentIndex = 0;
    private final JLabel label;
    private final Timer minuteur;

    public AnnouncementTicker(String initialText) {
        this(initialText, 10);
    }

    public AnnouncementTicker(String initialText, int intervalSeconds) {
        setLayout(new BorderLayout());
        setOpaque(false);

        label = new JLabel("", SwingConstants.CENTER);
        label.setFont(Polices.arabe(Font.BOLD, 24));
        label.setForeground(Color.WHITE);
        add(label, BorderLayout.CENTER);

        setAnnouncementText(initialText);

        int delaiMs = Math.max(3, intervalSeconds) * 1000;
        minuteur = new Timer(delaiMs, e -> nextAnnouncement());
        minuteur.start();
    }

    /**
     * Modifie dynamiquement la durée (en secondes) entre deux invocations/annonces.
     */
    public void setIntervalSeconds(int seconds) {
        int delaiMs = Math.max(3, seconds) * 1000;
        minuteur.setDelay(delaiMs);
        minuteur.setInitialDelay(delaiMs);
        minuteur.restart();
    }

    /**
     * Remplace les invocations/annonces : on découpe le texte à chaque "|".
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

        if (announcements.isEmpty()) {
            announcements.add("اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ");
            announcements.add("قال ﷺ : الدُّعَاءُ لَا يُرَدُّ بَيْنَ الأَذَانِ وَالإِقَامَةِ");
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
