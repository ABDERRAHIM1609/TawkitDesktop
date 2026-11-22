package com.tawkit.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Écran noir post-Adhan destiné à ne pas éblouir les fidèles dans la mosquée.
 * Affiche discrètement le compte à rebours de l'Iqama et l'état du micro.
 * Géré par le Membre 2.
 */
public class BlackScreenPanel extends JPanel {

    private final JLabel titleLabel;
    private final JLabel countdownLabel;
    private final JLabel micStatusLabel;

    // Couleurs douces pour préserver l'obscurité de la salle de prière
    private static final Color AMBER_MUTED = new Color(180, 130, 45, 180);
    private static final Color GRAY_MUTED = new Color(120, 120, 120, 160);
    private static final Color GREEN_MUTED = new Color(70, 140, 80, 180);

    public BlackScreenPanel() {
        setBackground(Color.BLACK);
        setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.CENTER;

        // Titre sobre
        titleLabel = new JLabel("TEMPS D'ATTENTE AVANT L'IQAMA", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        titleLabel.setForeground(GRAY_MUTED);
        gbc.gridy = 0;
        add(titleLabel, gbc);

        // Compte à rebours
        countdownLabel = new JLabel("Attente Iqama : --:--", SwingConstants.CENTER);
        countdownLabel.setFont(new Font("Segoe UI", Font.BOLD, 48));
        countdownLabel.setForeground(AMBER_MUTED);
        gbc.gridy = 1;
        add(countdownLabel, gbc);

        // Indicateur micro
        micStatusLabel = new JLabel("● Microphone actif (en écoute)", SwingConstants.CENTER);
        micStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        micStatusLabel.setForeground(GREEN_MUTED);
        gbc.gridy = 2;
        add(micStatusLabel, gbc);
    }

    /**
     * Met à jour le temps restant et l'état d'écoute du micro.
     * @param totalSecondsRemaining secondes restantes
     * @param micActive true si le micro est en écoute active
     */
    public void updateCountdown(int totalSecondsRemaining, boolean micActive) {
        int minutes = Math.max(0, totalSecondsRemaining / 60);
        int seconds = Math.max(0, totalSecondsRemaining % 60);

        countdownLabel.setText(String.format("Attente Iqama : %02d:%02d", minutes, seconds));

        if (micActive) {
            micStatusLabel.setText("● Microphone actif (en écoute)");
            micStatusLabel.setForeground(GREEN_MUTED);
        } else {
            micStatusLabel.setText("○ Minuteur seul (micro désactivé)");
            micStatusLabel.setForeground(GRAY_MUTED);
        }
    }

    public void reset() {
        countdownLabel.setText("Attente Iqama : --:--");
        micStatusLabel.setText("● Microphone actif (en écoute)");
    }
}
