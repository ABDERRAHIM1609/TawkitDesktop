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
 * L'écran sombre affiché pendant l'attente de l'Iqama (après l'Adhan).
 * Il est volontairement sombre pour ne pas éblouir les fidèles.
 * Il montre :
 *  - un grand cadran circulaire avec le temps restant (MM:SS),
 *  - l'état du délai de garde post-Adhan puis de l'écoute vocale intelligente,
 *  - une jauge discrète de confirmation vocale (0 % -> 100 %).
 *
 * On peut quitter cet écran avec le bouton ou la touche Espace / Entrée.
 */
public class BlackScreenPanel extends JPanel {

    // Codes d'état de l'analyse vocale transmis par PrayerStateController
    public static final int VOICE_STATE_SILENCE = 0;
    public static final int VOICE_STATE_NOISE_IGNORED = 1;
    public static final int VOICE_STATE_DETECTED = 2;

    private int totalSeconds = 600;        // durée totale de l'attente (10 minutes par défaut)
    private int remainingSeconds = 600;    // temps restant
    private boolean micActive = true;      // la détection vocale est-elle activée ?
    private int guardSecondsLeft = 0;      // secondes restantes avant l'activation du micro
    private int confirmationPercent = 0;   // progression de la confirmation vocale (0 à 100 %)
    private int voiceState = VOICE_STATE_SILENCE;
    private float animPhase = 0f;          // avancement de la petite animation du micro (0 à 1)

    private PrayerStateController stateController; // à qui on dit "l'Iqama a commencé"
    private MainFrame mainFrame;                   // pour les boutons réduire / fenêtre / fermer

    // Couleurs sombres (non éblouissantes)
    private static final Color FOND_HAUT = new Color(15, 3, 6);
    private static final Color FOND_BAS = new Color(8, 1, 3);
    private static final Color OR = new Color(245, 215, 110);
    private static final Color AMBRE = new Color(255, 205, 90);
    private static final Color ORANGE_DOUX = new Color(235, 165, 80);
    private static final Color GRIS = new Color(160, 160, 160);
    private static final Color VERT_MICRO = new Color(60, 190, 90);

    private JLabel prayerTitleLabel;
    private JLabel micStatusLabel;

    public BlackScreenPanel() {
        setLayout(new BorderLayout(0, 15));
        setBackground(Color.BLACK);
        setBorder(new EmptyBorder(16, 30, 25, 25));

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

    /**
     * Indique quel contrôleur prévenir quand on clique sur le bouton (appelé par MainFrame).
     */
    public void setPrayerStateController(PrayerStateController stateController) {
        this.stateController = stateController;
    }

    public void setMainFrame(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
    }

    private void declencherIqamaManuellement() {
        if (stateController != null) {
            stateController.finishIqamaWaiting();
        }
    }

    // ================= Zone haute : boutons fenêtre + titre de la prière et rappels =================
    private JPanel creerZoneHaute() {
        JPanel boutonsFenetre = MainFrame.creerBarreControleFenetre(
                () -> { if (mainFrame != null) mainFrame.minimizeWindow(); },
                () -> { if (mainFrame != null) mainFrame.toggleFullScreen(); },
                () -> { if (mainFrame != null) mainFrame.requestExit(); },
                () -> (mainFrame == null || mainFrame.isUndecorated()),
                true
        );

        JPanel barreHautFenetre = new JPanel(new BorderLayout());
        barreHautFenetre.setOpaque(false);
        barreHautFenetre.add(boutonsFenetre, BorderLayout.EAST);

        JPanel centreTextes = new JPanel();
        centreTextes.setLayout(new BoxLayout(centreTextes, BoxLayout.Y_AXIS));
        centreTextes.setOpaque(false);

        prayerTitleLabel = new JLabel("صلاة الظهر  •  Prière du Dohr", SwingConstants.CENTER);
        prayerTitleLabel.setAlignmentX(0.5f);
        prayerTitleLabel.setFont(Polices.arabe(Font.BOLD, 42));
        prayerTitleLabel.setForeground(OR);

        JLabel duaLabel = new JLabel("« الدُّعَاءُ لَا يُرَدُّ بَيْنَ الأَذَانِ وَالإِقَامَةِ »", SwingConstants.CENTER);
        duaLabel.setAlignmentX(0.5f);
        duaLabel.setFont(Polices.arabe(Font.BOLD, 26));
        duaLabel.setForeground(new Color(230, 200, 140, 210));

        JLabel rappelLabel = new JLabel("يرجى إغلاق الهواتف النقالة وتسوية الصفوف  •  Veuillez éteindre vos téléphones et aligner les rangs", SwingConstants.CENTER);
        rappelLabel.setAlignmentX(0.5f);
        rappelLabel.setFont(Polices.texte(Font.PLAIN, 16));
        rappelLabel.setForeground(GRIS);

        centreTextes.add(prayerTitleLabel);
        centreTextes.add(Box.createVerticalStrut(4));
        centreTextes.add(duaLabel);
        centreTextes.add(Box.createVerticalStrut(6));
        centreTextes.add(rappelLabel);

        JPanel zone = new JPanel(new BorderLayout(0, 2));
        zone.setOpaque(false);
        zone.add(barreHautFenetre, BorderLayout.NORTH);
        zone.add(centreTextes, BorderLayout.CENTER);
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
     * Dessine le cadran : un cercle, un arc doré qui rétrécit avec le temps, et le temps restant au centre.
     */
    private void dessinerCadran(Graphics2D g2, int w, int h) {
        int diametre = Math.min(320, Math.min(w, h) - 20);
        int cx = w / 2;
        int cy = h / 2;
        int x = cx - diametre / 2;
        int y = cy - diametre / 2;

        // 1. Fond du cadran
        g2.setColor(new Color(25, 4, 8, 180));
        g2.fillOval(x, y, diametre, diametre);

        // 2. Rail circulaire (le chemin sur lequel l'arc avance)
        g2.setColor(new Color(255, 215, 100, 25));
        g2.setStroke(new BasicStroke(8.0f));
        g2.drawOval(x, y, diametre, diametre);

        // 3. Arc de progression : 360° au début, 0° à la fin
        float progression = (totalSeconds > 0) ? (float) remainingSeconds / totalSeconds : 0f;
        float angle = progression * 360f;
        Arc2D.Float arc = new Arc2D.Float(x, y, diametre, diametre, 90, -angle, Arc2D.OPEN); // part du haut (90°)

        g2.setColor(new Color(255, 205, 90, 80)); // halo large et transparent
        g2.setStroke(new BasicStroke(16.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(arc);

        g2.setColor(OR);                           // trait doré fin par-dessus
        g2.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(arc);

        // 4. Le temps restant MM:SS en très grand
        int minutes = Math.max(0, remainingSeconds / 60);
        int secondes = Math.max(0, remainingSeconds % 60);
        String temps = String.format("%02d:%02d", minutes, secondes);
        g2.setFont(Polices.texte(Font.BOLD, 78));
        g2.setColor(AMBRE);
        PanneauDessin.ecrireCentre(g2, temps, cx, cy + g2.getFontMetrics().getAscent() / 4);

        // 5. Un libellé au-dessus (arabe) et un en dessous (français)
        g2.setFont(Polices.arabe(Font.BOLD, 22));
        g2.setColor(new Color(240, 210, 150));
        PanneauDessin.ecrireCentre(g2, "وقت انتظار الإقامة", cx, cy - 55);

        g2.setFont(Polices.texte(Font.BOLD, 14));
        g2.setColor(GRIS);
        PanneauDessin.ecrireCentre(g2, "TEMPS D'ATTENTE IQAMA", cx, cy + 55);
    }

    // ================= Zone basse : état du micro, jauge vocale et bouton =================
    private JPanel creerZoneBasse() {
        // Une seule "action" pour le bouton ET pour les touches Espace / Entrée
        AbstractAction declencher = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                declencherIqamaManuellement();
            }
        };
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "trigger_iqama");
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "trigger_iqama");
        getActionMap().put("trigger_iqama", declencher);

        // Ligne du micro : un texte dynamique + de petites barres animées
        micStatusLabel = new JLabel("● Microphone en écoute intelligente  •  الميكروفون يستمع بذكاء لنداء الإقامة", SwingConstants.CENTER);
        micStatusLabel.setFont(Polices.texte(Font.BOLD, 16));
        micStatusLabel.setForeground(VERT_MICRO);

        JPanel barresAnimees = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (!micActive || guardSecondsLeft > 0) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(voiceState == VOICE_STATE_DETECTED ? OR : VERT_MICRO);
                int amplitude = (voiceState == VOICE_STATE_DETECTED) ? 12 : 8;
                for (int i = 0; i < 5; i++) {
                    // La hauteur de chaque barre suit une vague (sinus) qui avance avec animPhase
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

        // Jauge discrète de confirmation vocale (0 % -> 100 %)
        JPanel jaugeConfirmation = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (!micActive) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int largeurBarre = Math.min(360, getWidth() - 40);
                int hauteurBarre = 8;
                int x = (getWidth() - largeurBarre) / 2;
                int y = (getHeight() - hauteurBarre) / 2;

                // Rail sombre discret
                g2.setColor(new Color(255, 255, 255, 24));
                g2.fillRoundRect(x, y, largeurBarre, hauteurBarre, hauteurBarre, hauteurBarre);

                // Remplissage progressif quand une voix humaine est détectée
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

        // Bouton pour passer tout de suite à la prière
        JButton bouton = new JButton("بدء الصلاة الآن (تخطي المؤقت)  •  Lancer l'Iqama maintenant (Espace)");
        bouton.setAlignmentX(0.5f);
        bouton.setFont(Polices.texte(Font.BOLD, 14));
        bouton.setForeground(OR);
        bouton.setBackground(new Color(50, 8, 14));
        bouton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(212, 175, 55, 140), 1, true),
                BorderFactory.createEmptyBorder(8, 20, 8, 20)));
        bouton.setFocusPainted(false);
        bouton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        bouton.setToolTipText("Cliquez ou appuyez sur ESPACE pour passer immédiatement au Dashboard");
        bouton.addActionListener(declencher);

        JPanel zone = new JPanel();
        zone.setLayout(new BoxLayout(zone, BoxLayout.Y_AXIS));
        zone.setOpaque(false);
        zone.add(ligneMicro);
        zone.add(Box.createVerticalStrut(6));
        zone.add(jaugeConfirmation);
        zone.add(Box.createVerticalStrut(10));
        zone.add(bouton);
        zone.add(Box.createVerticalStrut(8));
        return zone;
    }

    // ================= Méthodes appelées par PrayerStateController =================

    public void setPrayerName(String prayerName) {
        String nomArabe = DailyPrayerTimes.getArabicName(prayerName);
        prayerTitleLabel.setText("صلاة " + nomArabe + "  •  Prière du " + prayerName);
    }

    public void setTotalIqamaSeconds(int totalSecs) {
        totalSeconds = Math.max(1, totalSecs);
        remainingSeconds = totalSecs;
        repaint();
    }

    /**
     * Met à jour le temps restant et l'état général du micro (appelée chaque seconde).
     */
    public void updateCountdown(int secondsLeft, boolean micActive) {
        this.remainingSeconds = secondsLeft;
        this.micActive = micActive;
        rafraichirTexteMicro();
        repaint();
    }

    /**
     * Met à jour en direct le délai de garde post-Adhan et l'analyse vocale (appelée toutes les 100 ms).
     */
    public void updateVoiceFeedback(int guardSecondsLeft, int confirmationPercent, int voiceState) {
        this.guardSecondsLeft = Math.max(0, guardSecondsLeft);
        this.confirmationPercent = Math.max(0, Math.min(100, confirmationPercent));
        this.voiceState = voiceState;
        rafraichirTexteMicro();
        repaint();
    }

    private void rafraichirTexteMicro() {
        if (!micActive) {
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

    /**
     * Remet le temps restant et la jauge à leur état initial (avant d'afficher l'écran).
     */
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
        g2.setPaint(new GradientPaint(0, 0, FOND_HAUT, 0, getHeight(), FOND_BAS)); // dégradé très sombre
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }
}
