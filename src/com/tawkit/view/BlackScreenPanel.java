package com.tawkit.view;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Écran noir de recueillement post-Adhan destiné à ne pas éblouir les fidèles.
 * Affiche discrètement le compte à rebours de l'Iqama et l'état d'écoute du micro.
 * Géré par le Membre 2.
 */
public class BlackScreenPanel extends JPanel {

    private final JLabel titleLabel;
    private final JLabel countdownLabel;
    private final JLabel micStatusLabel;

    private static final Color AMBER_MUTED = new Color(220, 165, 60, 200);
    private static final Color GRAY_MUTED = new Color(140, 140, 140, 160);
    private static final Color GREEN_MUTED = new Color(80, 170, 95, 200);

    public BlackScreenPanel() {
        setBackground(Color.BLACK);
        setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.CENTER;

        // Titre sobre bilingue
        titleLabel = new JLabel("وقت انتظار الإقامة  •  TEMPS D'ATTENTE IQAMA", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 26));
        if (titleLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            titleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        }
        titleLabel.setForeground(GRAY_MUTED);
        gbc.gridy = 0;
        add(titleLabel, gbc);

        // Compte à rebours
        countdownLabel = new JLabel("Attente Iqama : --:--", SwingConstants.CENTER);
        countdownLabel.setFont(new Font("Segoe UI", Font.BOLD, 54));
        countdownLabel.setForeground(AMBER_MUTED);
        gbc.gridy = 1;
        add(countdownLabel, gbc);

        // Indicateur micro
        micStatusLabel = new JLabel("● Microphone actif (en écoute)  •  الميكروفون قيد الاستماع", SwingConstants.CENTER);
        micStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 17));
        micStatusLabel.setForeground(GREEN_MUTED);
        gbc.gridy = 2;
        add(micStatusLabel, gbc);
    }

    public void updateCountdown(int totalSecondsRemaining, boolean micActive) {
        int minutes = Math.max(0, totalSecondsRemaining / 60);
        int seconds = Math.max(0, totalSecondsRemaining % 60);

        countdownLabel.setText(String.format("Attente Iqama : %02d:%02d", minutes, seconds));

        if (micActive) {
            micStatusLabel.setText("● Microphone actif (en écoute)  •  الميكروفون قيد الاستماع");
            micStatusLabel.setForeground(GREEN_MUTED);
        } else {
            micStatusLabel.setText("○ Minuteur seul (micro désactivé)");
            micStatusLabel.setForeground(GRAY_MUTED);
        }
    }

    public void reset() {
        countdownLabel.setText("Attente Iqama : --:--");
        micStatusLabel.setText("● Microphone actif (en écoute)  •  الميكروفون قيد الاستماع");
    }
}
