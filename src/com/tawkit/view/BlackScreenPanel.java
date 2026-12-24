package com.tawkit.view;

import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.DailyPrayerTimes;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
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
 * L'écran sombre affiché après l'Adhan selon deux phases successives :
 *  1. Phase ATTENTE DE L'IQAMA (10 min par défaut) :
 *     - cadran doré (MM:SS), délai de garde (10 s) puis écoute vocale intelligente et jauge 0-100 %.
 *  2. Phase PRIÈRE EN COURS (après l'Iqama, 5 min par défaut, modifiable dans l'Admin) :
 *     - interface 100 % noire (Color.BLACK pur) anti-éblouissement pendant toute la durée de la Salat,
 *       microphone coupé, avec le compteur discret des 5 minutes avant retour automatique au Dashboard.
 */
public class BlackScreenPanel extends JPanel {

    // Codes d'état de l'analyse vocale transmis par PrayerStateController
    public static final int VOICE_STATE_SILENCE = 0;
    public static final int VOICE_STATE_NOISE_IGNORED = 1;
    public static final int VOICE_STATE_DETECTED = 2;

    private int totalSeconds = 600;          // durée totale du compteur actif (10 min puis 5 min)
    private int remainingSeconds = 600;      // temps restant
    private boolean micActive = true;        // la détection vocale est-elle activée ?
    private boolean prayerInProgress = false;// false = attente Iqama (10 min) | true = prière écran 100% noir (5 min)
    private int guardSecondsLeft = 0;        // secondes restantes avant l'activation du micro
    private int confirmationPercent = 0;     // progression de la confirmation vocale (0 à 100 %)
    private int voiceState = VOICE_STATE_SILENCE;
    private float animPhase = 0f;            // avancement de la petite animation du micro (0 à 1)
    private String nomPriereCourante = "Dohr";

    private PrayerStateController stateController;

    // Couleurs sombres de la phase 1 (attente Iqama)
    private static final Color FOND_HAUT = new Color(15, 3, 6);
    private static final Color FOND_BAS = new Color(8, 1, 3);
    private static final Color OR = new Color(245, 215, 110);
    private static final Color AMBRE = new Color(255, 205, 90);
    private static final Color ORANGE_DOUX = new Color(235, 165, 80);
    private static final Color GRIS = new Color(160, 160, 160);
    private static final Color VERT_MICRO = new Color(60, 190, 90);

    // Couleurs ultra-sobres de la phase 2 (écran 100 % noir pendant la durée de la prière)
    private static final Color OR_TAMISE_PRIERE = new Color(165, 142, 92);
    private static final Color GRIS_PRIERE = new Color(105, 105, 105);

    private JLabel prayerTitleLabel;
    private JLabel duaLabel;
    private JLabel rappelLabel;
    private JLabel micStatusLabel;
    private JButton actionButton;

    public BlackScreenPanel() {
        setLayout(new BorderLayout(0, 15));
        setBackground(Color.BLACK);
        setBorder(new EmptyBorder(30, 40, 25, 40));

        add(creerZoneHaute(), BorderLayout.NORTH);
        add(creerZoneCentrale(), BorderLayout.CENTER);
        add(creerZoneBasse(), BorderLayout.SOUTH);

        // Petite animation du micro : toutes les 80 ms on avance et on redessine
        Timer animation = new Timer(80, e -> {
            animPhase = (animPhase + 0.08f) % 1.0f;
            repaint();
        });
        animation.start();
    }

    public void setPrayerStateController(PrayerStateController stateController) {
        this.stateController = stateController;
    }

    /**
     * Bascule entre :
     *  - false : Phase 1 (attente de l'Iqama, compteur 10 min + microphone)
     *  - true  : Phase 2 (prière en cours après l'Iqama, interface 100 % noire + compteur 5 min)
     */
    public void setPrayerInProgressMode(boolean inPrayer) {
        this.prayerInProgress = inPrayer;
        if (inPrayer) {
            this.micActive = false;
            this.confirmationPercent = 0;
            this.guardSecondsLeft = 0;
        }
        appliquerStylePhase();
        rafraichirTexteMicro();
        repaint();
    }

    public boolean isPrayerInProgressMode() {
        return prayerInProgress;
    }

    private void declencherActionManuelle() {
        if (stateController == null) {
            return;
        }
        if (stateController.getCurrentState() == PrayerStateController.AppState.PRAYER_IN_PROGRESS) {
            stateController.finishPrayerSequence();
        } else {
            stateController.finishIqamaWaiting();
        }
    }

    // ================= Zone haute : titre de la prière et rappels =================
    private JPanel creerZoneHaute() {
        JPanel zone = new JPanel();
        zone.setLayout(new BoxLayout(zone, BoxLayout.Y_AXIS));
        zone.setOpaque(false);

        prayerTitleLabel = new JLabel("صلاة الظهر  •  Prière du Dohr", SwingConstants.CENTER);
        prayerTitleLabel.setAlignmentX(0.5f);
        prayerTitleLabel.setFont(Polices.arabe(Font.BOLD, 42));
        prayerTitleLabel.setForeground(OR);

        duaLabel = new JLabel("« الدُّعَاءُ لَا يُرَدُّ بَيْنَ الأَذَانِ وَالإِقَامَةِ »", SwingConstants.CENTER);
        duaLabel.setAlignmentX(0.5f);
        duaLabel.setFont(Polices.arabe(Font.BOLD, 26));
        duaLabel.setForeground(new Color(230, 200, 140, 210));

        rappelLabel = new JLabel("يرجى إغلاق الهواتف النقالة وتسوية الصفوف  •  Veuillez éteindre vos téléphones et aligner les rangs", SwingConstants.CENTER);
        rappelLabel.setAlignmentX(0.5f);
        rappelLabel.setFont(Polices.texte(Font.PLAIN, 16));
        rappelLabel.setForeground(GRIS);

        zone.add(prayerTitleLabel);
        zone.add(Box.createVerticalStrut(4));
        zone.add(duaLabel);
        zone.add(Box.createVerticalStrut(6));
        zone.add(rappelLabel);
        return zone;
    }

    // ================= Zone centrale : le grand cadran =================
    private JPanel creerZoneCentrale() {
        JPanel zone = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                dessinerCadran(g2, getWidth(), getHeight());
                g2.dispose();
            }
        };
        zone.setOpaque(false);
        return zone;
    }

    /**
     * Dessine le cadran du temps restant :
     *  - Doré lumineux pendant l'attente de l'Iqama (10 min),
     *  - Noir pur très tamisé anti-éblouissement pendant la durée de la prière (5 min).
     */
    private void dessinerCadran(Graphics2D g2, int w, int h) {
        int diametre = Math.min(320, Math.min(w, h) - 20);
        int cx = w / 2;
        int cy = h / 2;
        int x = cx - diametre / 2;
        int y = cy - diametre / 2;

        // 1. Fond du cadran (100 % noir pur pendant la prière)
        g2.setColor(prayerInProgress ? Color.BLACK : new Color(25, 4, 8, 180));
        g2.fillOval(x, y, diametre, diametre);

        // 2. Rail circulaire
        g2.setColor(prayerInProgress ? new Color(255, 255, 255, 16) : new Color(255, 215, 100, 25));
        g2.setStroke(new BasicStroke(prayerInProgress ? 4.0f : 8.0f));
        g2.drawOval(x, y, diametre, diametre);

        // 3. Arc de progression : 360° au début, 0° à la fin
        float progression = (totalSeconds > 0) ? (float) remainingSeconds / totalSeconds : 0f;
        float angle = progression * 360f;
        Arc2D.Float arc = new Arc2D.Float(x, y, diametre, diametre, 90, -angle, Arc2D.OPEN);

        if (!prayerInProgress) {
            g2.setColor(new Color(255, 205, 90, 80)); // halo large uniquement avant la prière
            g2.setStroke(new BasicStroke(16.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(arc);
        }

        g2.setColor(prayerInProgress ? new Color(150, 130, 80, 170) : OR);
        g2.setStroke(new BasicStroke(prayerInProgress ? 4.0f : 6.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(arc);

        // 4. Le temps restant MM:SS
        int minutes = Math.max(0, remainingSeconds / 60);
        int secondes = Math.max(0, remainingSeconds % 60);
        String temps = String.format("%02d:%02d", minutes, secondes);
        g2.setFont(Polices.texte(Font.BOLD, 78));
        g2.setColor(prayerInProgress ? OR_TAMISE_PRIERE : AMBRE);
        PanneauDessin.ecrireCentre(g2, temps, cx, cy + g2.getFontMetrics().getAscent() / 4);

        // 5. Libellés au-dessus (arabe) et en dessous (français) selon la phase
        g2.setFont(Polices.arabe(Font.BOLD, 22));
        g2.setColor(prayerInProgress ? new Color(155, 138, 100) : new Color(240, 210, 150));
        PanneauDessin.ecrireCentre(g2, prayerInProgress ? "مدة الصلاة" : "وقت انتظار الإقامة", cx, cy - 55);

        g2.setFont(Polices.texte(Font.BOLD, 14));
        g2.setColor(prayerInProgress ? GRIS_PRIERE : GRIS);
        PanneauDessin.ecrireCentre(g2, prayerInProgress ? "DURÉE DE LA PRIÈRE" : "TEMPS D'ATTENTE IQAMA", cx, cy + 55);
    }

    // ================= Zone basse : état du micro, jauge vocale et bouton =================
    private JPanel creerZoneBasse() {
        AbstractAction declencher = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                declencherActionManuelle();
            }
        };
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "trigger_iqama");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "trigger_iqama");
        getActionMap().put("trigger_iqama", declencher);

        micStatusLabel = new JLabel("● Microphone en écoute intelligente  •  الميكروفون يستمع بذكاء لنداء الإقامة", SwingConstants.CENTER);
        micStatusLabel.setFont(Polices.texte(Font.BOLD, 16));
        micStatusLabel.setForeground(VERT_MICRO);

        JPanel barresAnimees = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (prayerInProgress || !micActive || guardSecondsLeft > 0) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(voiceState == VOICE_STATE_DETECTED ? OR : VERT_MICRO);
                int amplitude = (voiceState == VOICE_STATE_DETECTED) ? 12 : 8;
                for (int i = 0; i < 5; i++) {
                    double decalage = (animPhase + i * 0.25) * Math.PI * 2;
                    int hauteurBarre = (int) (5 + amplitude * (Math.sin(decalage) + 1) / 2);
                    g2.fillRoundRect(i * 7, 18 - hauteurBarre, 4, hauteurBarre, 2, 2);
                }
                g2.dispose();
            }
        };
        barresAnimees.setPreferredSize(new Dimension(36, 18));
        barresAnimees.setOpaque(false);

        JPanel ligneMicro = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        ligneMicro.setOpaque(false);
        ligneMicro.add(micStatusLabel);
        ligneMicro.add(barresAnimees);

        // Jauge discrète de confirmation vocale (uniquement pendant l'attente de l'Iqama)
        JPanel jaugeConfirmation = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (prayerInProgress || !micActive) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int largeurBarre = Math.min(360, getWidth() - 40);
                int hauteurBarre = 8;
                int x = (getWidth() - largeurBarre) / 2;
                int y = (getHeight() - hauteurBarre) / 2;

                g2.setColor(new Color(255, 255, 255, 24));
                g2.fillRoundRect(x, y, largeurBarre, hauteurBarre, hauteurBarre, hauteurBarre);

                if (guardSecondsLeft <= 0 && confirmationPercent > 0) {
                    int largeurRemplie = Math.max(hauteurBarre, (largeurBarre * confirmationPercent) / 100);
                    g2.setPaint(new GradientPaint(x, y, VERT_MICRO, x + largeurBarre, y, OR));
                    g2.fillRoundRect(x, y, largeurRemplie, hauteurBarre, hauteurBarre, hauteurBarre);
                }

                g2.setColor(new Color(212, 175, 55, 55));
                g2.drawRoundRect(x, y, largeurBarre, hauteurBarre, hauteurBarre, hauteurBarre);
                g2.dispose();
            }
        };
        jaugeConfirmation.setPreferredSize(new Dimension(380, 14));
        jaugeConfirmation.setMaximumSize(new Dimension(420, 14));
        jaugeConfirmation.setOpaque(false);

        actionButton = new JButton("بدء الصلاة الآن (تخطي المؤقت)  •  Lancer l'Iqama maintenant (Espace)");
        actionButton.setAlignmentX(0.5f);
        actionButton.setFont(Polices.texte(Font.BOLD, 14));
        actionButton.setFocusPainted(false);
        actionButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        actionButton.addActionListener(declencher);

        JPanel zone = new JPanel();
        zone.setLayout(new BoxLayout(zone, BoxLayout.Y_AXIS));
        zone.setOpaque(false);
        zone.add(ligneMicro);
        zone.add(Box.createVerticalStrut(6));
        zone.add(jaugeConfirmation);
        zone.add(Box.createVerticalStrut(10));
        zone.add(actionButton);
        zone.add(Box.createVerticalStrut(8));

        appliquerStylePhase();
        return zone;
    }

    private void appliquerStylePhase() {
        String nomArabe = DailyPrayerTimes.getArabicName(nomPriereCourante);
        if (prayerInProgress) {
            // Phase 2 : interface 100 % noire sobre pendant la durée de la prière (5 min)
            prayerTitleLabel.setText("صلاة " + nomArabe + " جارية...  •  Prière du " + nomPriereCourante + " en cours");
            prayerTitleLabel.setForeground(OR_TAMISE_PRIERE);

            duaLabel.setText("« أَقِيمُوا صُفُوفَكُمْ وَتَرَاصُّوا »");
            duaLabel.setForeground(new Color(130, 120, 100));

            rappelLabel.setText("شاشة سوداء طوال مدة الصلاة لعدم إزعاج المصلين  •  Écran noir pendant la durée de la prière");
            rappelLabel.setForeground(GRIS_PRIERE);

            if (actionButton != null) {
                actionButton.setText("إنهاء وضع الصلاة والعودة للمواقيت  •  Terminer et revenir aux horaires (Espace)");
                actionButton.setForeground(new Color(145, 145, 145));
                actionButton.setBackground(new Color(12, 12, 12));
                actionButton.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(75, 75, 75), 1, true),
                        BorderFactory.createEmptyBorder(7, 18, 7, 18)));
            }
        } else {
            // Phase 1 : attente de l'Iqama (10 min + microphone)
            prayerTitleLabel.setText("صلاة " + nomArabe + "  •  Prière du " + nomPriereCourante);
            prayerTitleLabel.setForeground(OR);

            duaLabel.setText("« الدُّعَاءُ لَا يُرَدُّ بَيْنَ الأَذَانِ وَالإِقَامَةِ »");
            duaLabel.setForeground(new Color(230, 200, 140, 210));

            rappelLabel.setText("يرجى إغلاق الهواتف النقالة وتسوية الصفوف  •  Veuillez éteindre vos téléphones et aligner les rangs");
            rappelLabel.setForeground(GRIS);

            if (actionButton != null) {
                actionButton.setText("بدء الصلاة الآن (تخطي المؤقت)  •  Lancer l'Iqama maintenant (Espace)");
                actionButton.setForeground(OR);
                actionButton.setBackground(new Color(50, 8, 14));
                actionButton.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(212, 175, 55, 140), 1, true),
                        BorderFactory.createEmptyBorder(8, 20, 8, 20)));
            }
        }
    }

    // ================= Méthodes appelées par PrayerStateController =================

    public void setPrayerName(String prayerName) {
        this.nomPriereCourante = (prayerName != null) ? prayerName : "Dohr";
        appliquerStylePhase();
    }

    public void setTotalIqamaSeconds(int totalSecs) {
        totalSeconds = Math.max(1, totalSecs);
        remainingSeconds = totalSecs;
        repaint();
    }

    public void updateCountdown(int secondsLeft, boolean micActive) {
        this.remainingSeconds = secondsLeft;
        this.micActive = micActive;
        rafraichirTexteMicro();
        repaint();
    }

    public void updateVoiceFeedback(int guardSecondsLeft, int confirmationPercent, int voiceState) {
        this.guardSecondsLeft = Math.max(0, guardSecondsLeft);
        this.confirmationPercent = Math.max(0, Math.min(100, confirmationPercent));
        this.voiceState = voiceState;
        rafraichirTexteMicro();
        repaint();
    }

    private void rafraichirTexteMicro() {
        if (prayerInProgress) {
            micStatusLabel.setText("● شاشة سوداء أثناء أداء الصلاة (الميكروفون متوقف)  •  Prière en cours (Écran noir actif)");
            micStatusLabel.setForeground(GRIS_PRIERE);
        } else if (!micActive) {
            micStatusLabel.setText("○ Minuteur seul (Microphone désactivé)  •  الميكروفون غير مفعل");
            micStatusLabel.setForeground(GRIS);
        } else if (guardSecondsLeft > 0) {
            micStatusLabel.setText(String.format(
                    "⏳ Délai de garde post-Adhan : écoute dans %d s  •  مهلة الأمان بعد الأذان : %d ث",
                    guardSecondsLeft, guardSecondsLeft));
            micStatusLabel.setForeground(AMBRE);
        } else if (voiceState == VOICE_STATE_DETECTED || confirmationPercent >= 15) {
            micStatusLabel.setText(String.format(
                    "● Voix humaine détectée — Confirmation Iqama : %d %%  •  صوت بشري مكتشف (%d%%)",
                    confirmationPercent, confirmationPercent));
            micStatusLabel.setForeground(OR);
        } else if (voiceState == VOICE_STATE_NOISE_IGNORED) {
            micStatusLabel.setText("◌ Chuchotement ou bruit parasite ignoré  •  تم تجاهل همس أو ضجيج عابر");
            micStatusLabel.setForeground(ORANGE_DOUX);
        } else {
            micStatusLabel.setText("● Microphone en écoute intelligente (300-3400 Hz)  •  الميكروفون يستمع بذكاء لنداء الإقامة");
            micStatusLabel.setForeground(VERT_MICRO);
        }
    }

    public void reset() {
        remainingSeconds = totalSeconds;
        confirmationPercent = 0;
        voiceState = VOICE_STATE_SILENCE;
        repaint();
    }

    // ================= Fond =================
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        if (prayerInProgress) {
            // Interface 100 % noire pure pendant toute la durée de la prière
            g2.setColor(Color.BLACK);
        } else {
            g2.setPaint(new GradientPaint(0, 0, FOND_HAUT, 0, getHeight(), FOND_BAS));
        }
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }
}
