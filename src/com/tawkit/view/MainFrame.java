package com.tawkit.view;

import com.tawkit.controller.AdminDialog;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.TimeCheckService;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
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
import javax.swing.SwingUtilities;

/**
 * Conteneur Plein Écran & CardLayout de l'application Tawkit.
 * Géré par le Membre 2.
 */
public class MainFrame extends JFrame implements TimeCheckService.PrayerTimeListener {

    public static final String VIEW_DASHBOARD = "DASHBOARD";
    public static final String VIEW_BLACK_SCREEN = "BLACK_SCREEN";

    private final CardLayout cardLayout;
    private final JPanel cardsPanel;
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

        // Configuration Plein Écran sans bordures
        setUndecorated(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        cardsPanel = new JPanel(cardLayout);

        // 1. Initialisation des horaires du jour (Contrat d'intégration: Membre 2 appelle timeCheckService.getTodayTimes())
        DailyPrayerTimes todayTimes = timeCheckService.getTodayTimes();
        String gregorianDate = timeCheckService.getFormattedGregorianDate();
        String hijriDate = timeCheckService.getFormattedHijriDate();

        // 2. Création des vues
        dashboardPanel = new DashboardPanel(configManager, todayTimes, gregorianDate, hijriDate);
        blackScreenPanel = new BlackScreenPanel();

        // Ajout d'une petite icône d'engrenage discrète en haut à droite pour ouvrir l'Admin
        JButton gearButton = createDiscreetGearButton();
        JPanel dashboardWithGear = new JPanel(new BorderLayout());
        dashboardWithGear.setOpaque(false);
        dashboardWithGear.add(gearButton, BorderLayout.NORTH);
        dashboardWithGear.add(dashboardPanel, BorderLayout.CENTER);

        cardsPanel.add(dashboardWithGear, VIEW_DASHBOARD);
        cardsPanel.add(blackScreenPanel, VIEW_BLACK_SCREEN);

        getContentPane().add(cardsPanel, BorderLayout.CENTER);

        // Enregistrement des raccourcis clavier globaux (ECHAP et F12)
        setupKeyBindings();

        // Écoute des notifications de TimeCheckService
        timeCheckService.addListener(this);

        // Mettre en surbrillance la prochaine prière
        dashboardPanel.highlightNextPrayer(timeCheckService.getCurrentNextPrayer());
    }

    public void setPrayerStateController(PrayerStateController controller) {
        this.prayerStateController = controller;
    }

    private JButton createDiscreetGearButton() {
        JButton btn = new JButton("⚙") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Icône discrète semi-transparente
                g2.setColor(getModel().isRollover() ? new Color(212, 175, 55, 180) : new Color(255, 255, 255, 40));
                g2.setFont(new Font("Segoe UI Symbol", Font.BOLD, 18));
                g2.drawString("⚙", 8, 20);
                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(36, 26));
        btn.setFocusable(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setToolTipText("Paramètres d'administration (F12)");
        btn.addActionListener(e -> openAdminDialog());

        JPanel container = new JPanel(new BorderLayout());
        container.setOpaque(false);
        container.add(btn, BorderLayout.EAST);
        return btn;
    }

    private void setupKeyBindings() {
        JPanel root = (JPanel) getContentPane();

        // ECHAP : Quitter l'application
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "exit_app");
        root.getActionMap().put("exit_app", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int resp = JOptionPane.showConfirmDialog(
                        MainFrame.this,
                        "Voulez-vous quitter Tawkit Desktop ?",
                        "Quitter l'application",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE
                );
                if (resp == JOptionPane.YES_OPTION) {
                    System.exit(0);
                }
            }
        });

        // F12 : Ouvrir l'écran d'administration
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_F12, 0), "open_admin");
        root.getActionMap().put("open_admin", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openAdminDialog();
            }
        });

        // F11 : Basculer Plein écran / Fenêtré (bonus pratique pour le développement)
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "toggle_fullscreen");
        root.getActionMap().put("toggle_fullscreen", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
                boolean isUndecorated = isUndecorated();
                setUndecorated(!isUndecorated);
                if (!isUndecorated) {
                    setExtendedState(JFrame.MAXIMIZED_BOTH);
                } else {
                    setSize(1280, 800);
                    setLocationRelativeTo(null);
                }
                setVisible(true);
            }
        });
    }

    public void openAdminDialog() {
        if (adminDialog == null) {
            adminDialog = new AdminDialog(this, configManager, scheduleLoader, timeCheckService, prayerStateController);
        }
        adminDialog.setLocationRelativeTo(this);
        adminDialog.setVisible(true);
    }

    /**
     * Bascule vers l'écran noir de recueillement.
     * Appelé par le Membre 3 : PrayerStateController.
     */
    public void showBlackScreen() {
        SwingUtilities.invokeLater(() -> {
            blackScreenPanel.reset();
            cardLayout.show(cardsPanel, VIEW_BLACK_SCREEN);
            System.out.println("[MainFrame] Affichage basculé sur BLACK_SCREEN.");
        });
    }

    /**
     * Bascule vers le tableau de bord principal.
     * Appelé par le Membre 3 : PrayerStateController.
     */
    public void showDashboard() {
        SwingUtilities.invokeLater(() -> {
            cardLayout.show(cardsPanel, VIEW_DASHBOARD);
            System.out.println("[MainFrame] Affichage basculé sur DASHBOARD.");
        });
    }

    /**
     * Rafraîchissement à chaud suite à l'enregistrement de l'AdminDialog.
     */
    public void reloadUI() {
        reloadUI(configManager);
    }

    /**
     * Méthode publique permettant de mettre à jour instantanément le nom de la mosquée,
     * le message d'annonce et les horaires dès que l'administrateur clique sur "Enregistrer".
     */
    public void reloadUI(ConfigManager config) {
        SwingUtilities.invokeLater(() -> {
            DailyPrayerTimes times = timeCheckService.getTodayTimes();
            String gregorian = timeCheckService.getFormattedGregorianDate();
            String hijri = timeCheckService.getFormattedHijriDate();
            dashboardPanel.reloadUI(config, times, gregorian, hijri);
            dashboardPanel.highlightNextPrayer(timeCheckService.getCurrentNextPrayer());
            System.out.println("[MainFrame] UI rafraîchie avec succès.");
        });
    }

    // Callbacks TimeCheckService
    @Override
    public void onPrayerTimeReached(String prayerName) {
        // Le déclenchement de l'Adhan est géré par PrayerStateController
    }

    @Override
    public void onNextPrayerChanged(String nextPrayerName, java.time.LocalTime nextPrayerTime) {
        SwingUtilities.invokeLater(() -> dashboardPanel.highlightNextPrayer(nextPrayerName));
    }

    @Override
    public void onScheduleUpdated(DailyPrayerTimes todayTimes) {
        SwingUtilities.invokeLater(() -> {
            dashboardPanel.updatePrayerTimes(todayTimes);
            dashboardPanel.updateDates(
                    timeCheckService.getFormattedGregorianDate(),
                    timeCheckService.getFormattedHijriDate()
            );
        });
    }

    public DashboardPanel getDashboardPanel() {
        return dashboardPanel;
    }

    public BlackScreenPanel getBlackScreenPanel() {
        return blackScreenPanel;
    }
}
