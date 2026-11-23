package com.tawkit.view;

import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.I18n;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Arc2D;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * شاشة انتظار الإقامة الرصينة والجميلة (المحسنة)
 * Écran d'attente de l'Iqama haute lisibilité, non éblouissant et interactif.
 * Géré par le Membre 2.
 */
public class BlackScreenPanel extends JPanel {

    private String prayerName = "Dohr";
    private int totalSeconds = 600; // 10 minutes par défaut
    private int remainingSeconds = 600;
    private boolean micActive = true;

    private Runnable onManualIqamaTrigger;

    // Palette sombre non éblouissante (pour la quiétude des fidèles)
    private static final Color BG_DARK_TOP = new Color(15, 3, 6);
    private static final Color BG_DARK_BOTTOM = new Color(8, 1, 3);
    private static final Color COLOR_GOLD = new Color(245, 215, 110);
    private static final Color COLOR_AMBER = new Color(255, 205, 90);
    private static final Color COLOR_MUTED_GRAY = new Color(160, 160, 160);
    private static final Color COLOR_GREEN_MIC = new Color(60, 190, 90);

    private final JLabel prayerTitleLabel;
    private final JLabel duaHadithLabel;
    private final JLabel reminderLabel;
    private final JLabel micStatusLabel;
    private final JButton triggerNowButton;

    private float animPhase = 0f;
    private final Timer animTimer;

    public BlackScreenPanel() {
        setLayout(new BorderLayout(0, 15));
        setBackground(Color.BLACK);
        setBorder(new EmptyBorder(30, 40, 25, 40));

        // ================= ZONE HAUTE : TITRE DE LA PRIÈRE & RAPPELS =================
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setOpaque(false);

        prayerTitleLabel = new JLabel("صلاة الظهر  •  Prière du Dohr", SwingConstants.CENTER);
        prayerTitleLabel.setAlignmentX(0.5f);
        prayerTitleLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 42));
        if (prayerTitleLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            prayerTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        }
        prayerTitleLabel.setForeground(COLOR_GOLD);

        duaHadithLabel = new JLabel("« الدُّعَاءُ لَا يُرَدُّ بَيْنَ الأَذَانِ وَالإِقَامَةِ »", SwingConstants.CENTER);
        duaHadithLabel.setAlignmentX(0.5f);
        duaHadithLabel.setFont(new Font("Traditional Arabic", Font.BOLD, 26));
        if (duaHadithLabel.getFont().getName().equalsIgnoreCase("Dialog")) {
            duaHadithLabel.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        }
        duaHadithLabel.setForeground(new Color(230, 200, 140, 210));

        reminderLabel = new JLabel("يرجى إغلاق الهواتف النقالة وتسوية الصفوف  •  Veuillez éteindre vos téléphones et aligner les rangs", SwingConstants.CENTER);
        reminderLabel.setAlignmentX(0.5f);
        reminderLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        reminderLabel.setForeground(COLOR_MUTED_GRAY);

        topPanel.add(prayerTitleLabel);
        topPanel.add(Box.createVerticalStrut(4));
        topPanel.add(duaHadithLabel);
        topPanel.add(Box.createVerticalStrut(6));
        topPanel.add(reminderLabel);

        add(topPanel, BorderLayout.NORTH);

        // ================= ZONE CENTRALE : GRAND CADRAN CIRCULAIRE =================
        JPanel centerPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int diameter = Math.min(320, Math.min(w, h) - 20);
                int cx = w / 2;
                int cy = h / 2;
                int x = cx - diameter / 2;
                int y = cy - diameter / 2;

                // 1. Fond du cadran circulaire avec gradient tamisé
                g2.setColor(new Color(25, 4, 8, 180));
                g2.fillOval(x, y, diameter, diameter);

                // 2. Rail circulaire arrière-plan
                g2.setColor(new Color(255, 215, 100, 25));
                g2.setStroke(new BasicStroke(8.0f));
                g2.drawOval(x, y, diameter, diameter);

                // 3. Arc de progression proportionnel au temps restant
                float progress = (totalSeconds > 0) ? (float) remainingSeconds / totalSeconds : 0f;
                float angle = progress * 360f;

                g2.setColor(new Color(255, 205, 90, 80));
                g2.setStroke(new BasicStroke(16.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Arc2D.Float(x, y, diameter, diameter, 90, -angle, Arc2D.OPEN));

                g2.setColor(COLOR_GOLD);
                g2.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Arc2D.Float(x, y, diameter, diameter, 90, -angle, Arc2D.OPEN));

                // 4. Affichage du décompte MM:SS en très grand
                int mins = Math.max(0, remainingSeconds / 60);
                int secs = Math.max(0, remainingSeconds % 60);
                String timeStr = String.format("%02d:%02d", mins, secs);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 78));
                g2.setColor(COLOR_AMBER);
                FontMetrics fmTime = g2.getFontMetrics();
                int tx = cx - fmTime.stringWidth(timeStr) / 2;
                int ty = cy + fmTime.getAscent() / 4;
                g2.drawString(timeStr, tx, ty);

                // 5. Libellé au-dessus et en-dessous
                g2.setFont(new Font("Traditional Arabic", Font.BOLD, 22));
                if (g2.getFont().getName().equalsIgnoreCase("Dialog")) {
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 17));
                }
                g2.setColor(new Color(240, 210, 150));
                String subAr = "وقت انتظار الإقامة";
                FontMetrics fmSub = g2.getFontMetrics();
                g2.drawString(subAr, cx - fmSub.stringWidth(subAr) / 2, cy - 55);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                g2.setColor(COLOR_MUTED_GRAY);
                String subFr = "TEMPS D'ATTENTE IQAMA";
                FontMetrics fmFr = g2.getFontMetrics();
                g2.drawString(subFr, cx - fmFr.stringWidth(subFr) / 2, cy + 55);

                g2.dispose();
            }
        };
        centerPanel.setOpaque(false);
        add(centerPanel, BorderLayout.CENTER);

        // ================= ZONE BASSE : ÉCOUTE MICRO & BOUTON D'ACTION =================
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setOpaque(false);

        // Indicateur micro avec petites barres réactives
        JPanel micRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        micRow.setOpaque(false);

        micStatusLabel = new JLabel("● Microphone en écoute pour l'Iqama  •  الميكروفون يستمع لنداء الإقامة", SwingConstants.CENTER);
        micStatusLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        micStatusLabel.setForeground(COLOR_GREEN_MIC);

        JPanel waveAnim = new JPanel() {
            {
                setPreferredSize(new Dimension(36, 18));
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (!micActive) return;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(COLOR_GREEN_MIC);

                for (int i = 0; i < 5; i++) {
                    double offset = (animPhase + i * 0.25) * Math.PI * 2;
                    int barH = (int) (6 + 8 * (Math.sin(offset) + 1) / 2);
                    g2.fillRoundRect(i * 7, 18 - barH, 4, barH, 2, 2);
                }
                g2.dispose();
            }
        };

        micRow.add(micStatusLabel);
        micRow.add(waveAnim);

        // Bouton de déclenchement manuel immédiat (très pratique pour tester ou actionner la prière)
        triggerNowButton = new JButton("بدء الصلاة الآن (تخطي المؤقت)  •  Lancer l'Iqama maintenant (Espace)");
        triggerNowButton.setAlignmentX(0.5f);
        triggerNowButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        triggerNowButton.setForeground(COLOR_GOLD);
        triggerNowButton.setBackground(new Color(50, 8, 14));
        triggerNowButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(212, 175, 55, 140), 1, true),
                BorderFactory.createEmptyBorder(8, 20, 8, 20)
        ));
        triggerNowButton.setFocusPainted(false);
        triggerNowButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        triggerNowButton.setToolTipText("Cliquez ou appuyez sur ESPACE pour passer immédiatement au Dashboard");
        triggerNowButton.addActionListener(e -> triggerIqamaManual());

        bottomPanel.add(micRow);
        bottomPanel.add(Box.createVerticalStrut(10));
        bottomPanel.add(triggerNowButton);
        bottomPanel.add(Box.createVerticalStrut(10));

        add(bottomPanel, BorderLayout.SOUTH);

        // Raccourci clavier ESPACE / ENTRÉE pour déclencher l'Iqama manuellement
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "trigger_iqama");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "trigger_iqama");
        getActionMap().put("trigger_iqama", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                triggerIqamaManual();
            }
        });

        // Animation douce du micro
        animTimer = new Timer(80, e -> {
            animPhase = (animPhase + 0.08f) % 1.0f;
            repaint();
        });
        animTimer.start();
    }

    public void setOnManualIqamaTrigger(Runnable trigger) {
        this.onManualIqamaTrigger = trigger;
    }

    private void triggerIqamaManual() {
        System.out.println("[BlackScreenPanel] Déclenchement manuel de l'Iqama (Bouton / Espace).");
        if (onManualIqamaTrigger != null) {
            onManualIqamaTrigger.run();
        }
    }

    public void setPrayerName(String prayerName) {
        this.prayerName = (prayerName != null) ? prayerName : "Prière";
        String arName = DailyPrayerTimes.getArabicName(prayerName);
        prayerTitleLabel.setText("صلاة " + arName + "  •  Prière du " + prayerName);
    }

    public void setTotalIqamaSeconds(int totalSecs) {
        this.totalSeconds = Math.max(1, totalSecs);
        this.remainingSeconds = totalSecs;
        repaint();
    }

    public void updateCountdown(int totalSecondsRemaining, boolean micActive) {
        this.remainingSeconds = totalSecondsRemaining;
        this.micActive = micActive;

        if (micActive) {
            micStatusLabel.setText("● Microphone en écoute pour l'Iqama  •  الميكروفون يستمع لنداء الإقامة");
            micStatusLabel.setForeground(COLOR_GREEN_MIC);
        } else {
            micStatusLabel.setText("○ Minuteur seul (Microphone désactivé)  •  الميكروفون غير مفعل");
            micStatusLabel.setForeground(COLOR_MUTED_GRAY);
        }
        repaint();
    }

    public void reset() {
        this.remainingSeconds = this.totalSeconds;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Fond nuit profonde non éblouissant
        g2.setPaint(new GradientPaint(0, 0, BG_DARK_TOP, 0, h, BG_DARK_BOTTOM));
        g2.fillRect(0, 0, w, h);

        g2.dispose();
    }
}
