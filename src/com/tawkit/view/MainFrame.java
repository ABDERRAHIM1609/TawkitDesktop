package com.tawkit.view;

import com.tawkit.controller.AdminDialog;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * La fenêtre principale de l'application. Elle contient deux "cartes" empilées
 * dont une seule est visible à la fois (CardLayout) :
 *  - le tableau de bord (DashboardPanel)
 *  - l'écran noir d'attente de l'Iqama (BlackScreenPanel)
 *
 * Elle utilise les boutons natifs Windows (—, ❐, ✕) dans la barre supérieure,
 * et F11 permet de basculer en mode TV plein écran sans bordure.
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

        // Fenêtre standard maximisée avec la barre de contrôle native de Windows (—, ❐, ✕)
        setUndecorated(false);
        setResizable(true);
        setMinimumSize(new Dimension(960, 620));
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                requestExit();
            }
        });

        // Les deux écrans
        dashboardPanel = new DashboardPanel(configManager, timeCheckService.getTodayTimes(), timeCheckService);
        dashboardPanel.setMainFrame(this);
        blackScreenPanel = new BlackScreenPanel();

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

        // F11 : basculer entre mode fenêtre Windows et plein écran TV sans bordure
        ajouterRaccourci(racine, KeyEvent.VK_F11, "toggle_fullscreen", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleFullScreen();
            }
        });
    }

    private void ajouterRaccourci(JPanel racine, int touche, String nom, AbstractAction action) {
        racine.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(touche, 0), nom);
        racine.getActionMap().put(nom, action);
    }

    /**
     * Bascule entre le mode fenêtre Windows (avec barre —, ❐, ✕) et le mode plein écran TV sans bordure (F11).
     */
    public void toggleFullScreen() {
        boolean sansBordureActuel = isUndecorated();
        dispose();
        setUndecorated(!sansBordureActuel);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setVisible(true);
    }

    /**
     * Demande confirmation puis ferme proprement l'application.
     */
    public void requestExit() {
        int reponse = JOptionPane.showConfirmDialog(this,
                I18n.get("msg.exit.confirm"), I18n.get("msg.exit.title"),
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (reponse == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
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
