package com.tawkit.view;

import com.tawkit.controller.AdminDialog;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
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

        // Configuration Plein Écran
        setUndecorated(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        cardsPanel = new JPanel(cardLayout);

        // 1. Initialisation des horaires
        DailyPrayerTimes todayTimes = timeCheckService.getTodayTimes();

        // 2. Création des vues
        dashboardPanel = new DashboardPanel(configManager, todayTimes, timeCheckService);
        blackScreenPanel = new BlackScreenPanel();

        // Clic sur le menu hamburger ouvre l'Admin
        dashboardPanel.setOnMenuClickListener(this::openAdminDialog);

        cardsPanel.add(dashboardPanel, VIEW_DASHBOARD);
        cardsPanel.add(blackScreenPanel, VIEW_BLACK_SCREEN);

        getContentPane().add(cardsPanel, BorderLayout.CENTER);

        // Enregistrement des raccourcis clavier globaux
        setupKeyBindings();

        // Écoute des notifications de TimeCheckService
        timeCheckService.addListener(this);

        // Mettre en surbrillance la prochaine prière
        dashboardPanel.highlightNextPrayer(timeCheckService.getCurrentNextPrayer());
    }

    public void setPrayerStateController(PrayerStateController controller) {
        this.prayerStateController = controller;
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
                        I18n.get("msg.exit.confirm"),
                        I18n.get("msg.exit.title"),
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

        // F11 : Basculer Plein écran / Fenêtré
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

    public void showBlackScreen() {
        SwingUtilities.invokeLater(() -> {
            blackScreenPanel.reset();
            cardLayout.show(cardsPanel, VIEW_BLACK_SCREEN);
            System.out.println("[MainFrame] Affichage basculé sur BLACK_SCREEN.");
        });
    }

    public void showDashboard() {
        SwingUtilities.invokeLater(() -> {
            cardLayout.show(cardsPanel, VIEW_DASHBOARD);
            System.out.println("[MainFrame] Affichage basculé sur DASHBOARD.");
        });
    }

    public void reloadUI() {
        reloadUI(configManager);
    }

    public void reloadUI(ConfigManager config) {
        SwingUtilities.invokeLater(() -> {
            DailyPrayerTimes times = timeCheckService.getTodayTimes();
            dashboardPanel.reloadUI(config, times);
            dashboardPanel.highlightNextPrayer(timeCheckService.getCurrentNextPrayer());
            System.out.println("[MainFrame] UI rafraîchie avec succès.");
        });
    }

    @Override
    public void onPrayerTimeReached(String prayerName) {
    }

    @Override
    public void onNextPrayerChanged(String nextPrayerName, java.time.LocalTime nextPrayerTime) {
        SwingUtilities.invokeLater(() -> dashboardPanel.highlightNextPrayer(nextPrayerName));
    }

    @Override
    public void onScheduleUpdated(DailyPrayerTimes todayTimes) {
        SwingUtilities.invokeLater(() -> dashboardPanel.updatePrayerTimes(todayTimes));
    }

    public DashboardPanel getDashboardPanel() {
        return dashboardPanel;
    }

    public BlackScreenPanel getBlackScreenPanel() {
        return blackScreenPanel;
    }
}
