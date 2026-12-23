package com.tawkit.view;

import com.tawkit.controller.AdminDialog;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * La fenêtre principale, en plein écran. Elle contient deux "cartes" empilées
 * dont une seule est visible à la fois (c'est le rôle du CardLayout) :
 *  - le tableau de bord (DashboardPanel)
 *  - l'écran noir d'attente de l'Iqama (BlackScreenPanel)
 *
 * Raccourcis clavier :  F12 = administration,  F11 = plein écran / fenêtre,  Échap = quitter.
 */
public class MainFrame extends JFrame {

    private static final String VUE_DASHBOARD = "DASHBOARD";
    private static final String VUE_BLACK_SCREEN = "BLACK_SCREEN";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardsPanel = new JPanel(cardLayout);
    private final DashboardPanel dashboardPanel;
    private final BlackScreenPanel blackScreenPanel;

    private final ConfigManager configManager;
    private final CsvScheduleLoader scheduleLoader;
    private final TimeCheckService timeCheckService;
    private PrayerStateController prayerStateController;

    private AdminDialog adminDialog;

    public MainFrame(ConfigManager configManager, CsvScheduleLoader scheduleLoader,
                     TimeCheckService timeCheckService) {
        super("Tawkit Desktop - Affichage Mosquée");
        this.configManager = configManager;
        this.scheduleLoader = scheduleLoader;
        this.timeCheckService = timeCheckService;

        // Plein écran sans bordure au démarrage (redimensionnable en mode fenêtre)
        setUndecorated(true);
        setResizable(true);
        setMinimumSize(new Dimension(960, 620));
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Les deux écrans
        dashboardPanel = new DashboardPanel(configManager, timeCheckService.getTodayTimes(), timeCheckService);
        dashboardPanel.setMainFrame(this);
        blackScreenPanel = new BlackScreenPanel();
        blackScreenPanel.setMainFrame(this);

        cardsPanel.add(dashboardPanel, VUE_DASHBOARD);
        cardsPanel.add(blackScreenPanel, VUE_BLACK_SCREEN);
        getContentPane().add(cardsPanel, BorderLayout.CENTER);

        ajouterRaccourcis();
    }

    /**
     * Indique le contrôleur (appelé dans Main, une fois que tout est créé).
     */
    public void setPrayerStateController(PrayerStateController controller) {
        this.prayerStateController = controller;
        blackScreenPanel.setPrayerStateController(controller);
    }

    // ================= Raccourcis clavier =================
    private void ajouterRaccourcis() {
        JPanel racine = (JPanel) getContentPane();

        // Échap : quitter (avec confirmation)
        ajouterRaccourci(racine, KeyEvent.VK_ESCAPE, "exit_app", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                requestExit();
            }
        });

        // F12 : ouvrir l'administration
        ajouterRaccourci(racine, KeyEvent.VK_F12, "open_admin", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openAdminDialog();
            }
        });

        // F11 : basculer entre plein écran et fenêtre normale
        ajouterRaccourci(racine, KeyEvent.VK_F11, "toggle_fullscreen", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleFullScreen();
            }
        });
    }

    /**
     * Associe une touche à une action : quand on appuie sur la touche, l'action s'exécute.
     */
    private void ajouterRaccourci(JPanel racine, int touche, String nom, AbstractAction action) {
        racine.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(touche, 0), nom);
        racine.getActionMap().put(nom, action);
    }

    /**
     * Met la fenêtre en arrière-plan dans la barre des tâches Windows (bouton "—").
     */
    public void minimizeWindow() {
        setExtendedState(getExtendedState() | JFrame.ICONIFIED);
    }

    /**
     * Bascule entre le mode plein écran TV sans bordure et une fenêtre redimensionnable (bouton "❐" ou F11).
     */
    public void toggleFullScreen() {
        boolean etaitPleinEcran = isUndecorated();
        dispose(); // il faut fermer temporairement la fenêtre pour changer ses bordures Windows
        setUndecorated(!etaitPleinEcran);
        if (etaitPleinEcran) {
            setExtendedState(JFrame.NORMAL);
            setSize(1280, 760);
            setLocationRelativeTo(null);
        } else {
            setExtendedState(JFrame.MAXIMIZED_BOTH);
        }
        setVisible(true);
    }

    /**
     * Demande confirmation puis ferme proprement l'application (bouton "✕" ou touche Échap).
     */
    public void requestExit() {
        int reponse = JOptionPane.showConfirmDialog(this,
                I18n.get("msg.exit.confirm"), I18n.get("msg.exit.title"),
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (reponse == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
    }

    /**
     * Crée la barre des 3 boutons de fenêtre (Réduire —, Taille / Fenêtre ❐, Fermer ✕)
     * affichée en haut à droite de l'écran.
     */
    public static JPanel creerBarreControleFenetre(Runnable onMinimize, Runnable onToggleSize,
                                                   Runnable onClose, java.util.function.BooleanSupplier isFullScreen,
                                                   boolean modeSombreDiscret) {
        JPanel barre = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        barre.setOpaque(false);

        Color couleurIconeNormale = modeSombreDiscret ? new Color(175, 175, 175) : new Color(245, 235, 220);
        Color couleurSurvolNormal = new Color(255, 255, 255, 38);
        Color couleurSurvolFermer = new Color(220, 53, 69);

        // 1. Bouton Réduire (arrière-plan / barre des tâches)
        JButton btnMinimiser = creerBoutonFenetre(couleurIconeNormale, couleurSurvolNormal, false,
                "Réduire en arrière-plan  •  تصغير النافذة", (g2, w, h) -> {
                    g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int y = h / 2 + 3;
                    g2.drawLine(10, y, w - 10, y);
                });
        btnMinimiser.addActionListener(e -> onMinimize.run());

        // 2. Bouton Réduire la taille / Plein écran (F11)
        JButton btnTaille = creerBoutonFenetre(couleurIconeNormale, couleurSurvolNormal, false,
                "Mode fenêtre / Plein écran (F11)  •  تغيير حجم النافذة", (g2, w, h) -> {
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    if (isFullScreen.getAsBoolean()) {
                        // Deux petits rectangles superposés = réduire en mode fenêtre
                        g2.drawRect(11, 7, 9, 8);
                        g2.drawRect(9, 10, 9, 8);
                    } else {
                        // Un grand rectangle = agrandir en plein écran
                        g2.drawRect(9, 7, 12, 11);
                    }
                });
        btnTaille.addActionListener(e -> onToggleSize.run());

        // 3. Bouton Fermer (✕)
        JButton btnFermer = creerBoutonFenetre(couleurIconeNormale, couleurSurvolFermer, true,
                "Fermer l'application (Échap)  •  إغلاق البرنامج", (g2, w, h) -> {
                    g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(10, 7, w - 10, h - 7);
                    g2.drawLine(w - 10, 7, 10, h - 7);
                });
        btnFermer.addActionListener(e -> onClose.run());

        barre.add(btnMinimiser);
        barre.add(btnTaille);
        barre.add(btnFermer);
        return barre;
    }

    private interface DessinateurIcone {
        void dessiner(Graphics2D g2, int w, int h);
    }

    private static JButton creerBoutonFenetre(Color couleurIcone, Color fondSurvol, boolean iconeBlancheAuSurvol,
                                              String infobulle, DessinateurIcone dessinateur) {
        JButton btn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean survol = getModel().isRollover();
                if (survol) {
                    g2.setColor(fondSurvol);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                } else {
                    g2.setColor(new Color(0, 0, 0, 45));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                }
                g2.setColor((survol && iconeBlancheAuSurvol) ? Color.WHITE
                        : (survol ? new Color(248, 222, 128) : couleurIcone));
                dessinateur.dessiner(g2, getWidth(), getHeight());
                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(30, 24));
        btn.setFocusable(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setToolTipText(infobulle);
        return btn;
    }

    // ================= Changement d'écran =================

    public void openAdminDialog() {
        if (adminDialog == null) {
            adminDialog = new AdminDialog(this, configManager, scheduleLoader, timeCheckService, prayerStateController);
        } else {
            adminDialog.refreshAvailableScheduleFiles();
        }
        adminDialog.setLocationRelativeTo(this);
        adminDialog.setVisible(true);
    }

    public void showBlackScreen() {
        blackScreenPanel.reset();
        cardLayout.show(cardsPanel, VUE_BLACK_SCREEN);
    }

    public void showDashboard() {
        cardLayout.show(cardsPanel, VUE_DASHBOARD);
    }

    /**
     * Met le tableau de bord à jour après un enregistrement dans l'administration.
     */
    public void reloadUI() {
        dashboardPanel.reloadUI();
    }

    public BlackScreenPanel getBlackScreenPanel() {
        return blackScreenPanel;
    }
}
