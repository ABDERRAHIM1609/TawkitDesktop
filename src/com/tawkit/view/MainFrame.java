package com.tawkit.view;

import com.tawkit.controller.AdminDialog;
import com.tawkit.controller.PrayerStateController;
import com.tawkit.model.ConfigManager;
import com.tawkit.model.CsvScheduleLoader;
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

        // Plein écran sans bordure
        setUndecorated(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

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
                int reponse = JOptionPane.showConfirmDialog(MainFrame.this,
                        I18n.get("msg.exit.confirm"), I18n.get("msg.exit.title"),
                        JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (reponse == JOptionPane.YES_OPTION) {
                    System.exit(0);
                }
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
                basculerPleinEcran();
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

    private void basculerPleinEcran() {
        boolean etaitPleinEcran = isUndecorated();
        dispose(); // il faut fermer la fenêtre pour pouvoir changer ses bordures
        setUndecorated(!etaitPleinEcran);
        if (etaitPleinEcran) {
            setSize(1280, 800); // on passe en fenêtre normale
            setLocationRelativeTo(null);
        } else {
            setExtendedState(JFrame.MAXIMIZED_BOTH);
        }
        setVisible(true);
    }

    // ================= Changement d'écran =================

    public void openAdminDialog() {
        if (adminDialog == null) {
            adminDialog = new AdminDialog(this, configManager, scheduleLoader, timeCheckService, prayerStateController);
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
