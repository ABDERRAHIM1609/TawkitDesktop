package com.tawkit.view;

import com.tawkit.model.ConfigManager;
import com.tawkit.model.DailyPrayerTimes;
import com.tawkit.model.I18n;
import com.tawkit.model.TimeCheckService;
import com.tawkit.view.PanneauDessin.Dessin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * L'écran principal (affiché sur les télévisions de la mosquée). De haut en bas :
 *  - la barre du haut : menu, drapeaux, météo | date et nom de la mosquée | Chourouq et Duha
 *  - la grande horloge, avec l'emblème à gauche et le compte à rebours à droite
 *  - le verset coranique
 *  - les 5 cartes de prière (une par prière)
 *  - le bandeau d'annonces en bas
 */
public class DashboardPanel extends JPanel {

    private final ConfigManager configManager;
    private final TimeCheckService timeCheckService;
    private MainFrame mainFrame; // pour ouvrir l'administration quand on clique sur le menu

    // Les textes qui changent : on les garde pour pouvoir les modifier plus tard
    private JLabel dateLineLabel;
    private JLabel mosqueNameLabel;
    private JLabel shuruqTimeLabel;
    private JLabel duhaTimeLabel;
    private JLabel weatherTempLabel;
    private JLabel weatherMinMaxLabel;
    private JLabel clockHourMinLabel;
    private JLabel clockSecondsLabel;
    private JLabel clockAmPmLabel;
    private JLabel countdownTimeLabel;
    private JLabel countdownTargetLabel;
    private JLabel quranVerseLabel;
    private final List<String> quranVerses = new ArrayList<>();
    private int currentVerseIndex = 0;
    private Timer verseRotationTimer;
    private AnnouncementTicker ticker;

    // Les 5 cartes de prière, rangées par nom en minuscules ("dohr" -> carte du Dohr)
    private final Map<String, PrayerCardPanel> cardMap = new LinkedHashMap<>();
    private DailyPrayerTimes horairesAffiches; // les horaires actuellement affichés sur les cartes

    // Couleurs
    private static final Color FOND_HAUT = new Color(118, 12, 24);
    private static final Color FOND_BAS = new Color(60, 4, 10);
    private static final Color OR = new Color(248, 222, 128);

    private static final DateTimeFormatter FORMAT_24H = DateTimeFormatter.ofPattern("H:mm");
    private static final DateTimeFormatter FORMAT_12H = DateTimeFormatter.ofPattern("h:mm");
    private static final DateTimeFormatter FORMAT_SECONDES = DateTimeFormatter.ofPattern("ss");

    public DashboardPanel(ConfigManager configManager, DailyPrayerTimes initialTimes,
                          TimeCheckService timeCheckService) {
        this.configManager = configManager;
        this.timeCheckService = timeCheckService;
        this.horairesAffiches = initialTimes;

        setLayout(new BorderLayout(0, 8));
        setOpaque(true);
        setBorder(new EmptyBorder(14, 25, 12, 25));

        // Tout ce qui est au-dessus des cartes (barre du haut, horloge, verset)
        JPanel partieHaute = new JPanel();
        partieHaute.setLayout(new BoxLayout(partieHaute, BoxLayout.Y_AXIS));
        partieHaute.setOpaque(false);
        partieHaute.add(creerBarreDuHaut(initialTimes));
        partieHaute.add(Box.createVerticalStrut(8));
        partieHaute.add(creerZoneHorloge());
        partieHaute.add(Box.createVerticalStrut(6));
        partieHaute.add(creerVerset());
        partieHaute.add(Box.createVerticalStrut(8));

        add(partieHaute, BorderLayout.NORTH);
        add(creerCartesDePriere(initialTimes), BorderLayout.CENTER);
        add(creerBandeauAnnonces(), BorderLayout.SOUTH);

        // Toutes les 500 ms, on met à jour l'horloge et le compte à rebours
        Timer minuteur = new Timer(500, e -> updateClockAndWidgets());
        minuteur.setInitialDelay(0); // la première mise à jour se fait tout de suite
        minuteur.start();
    }

    /**
     * Indique la fenêtre principale (appelé par MainFrame).
     */
    public void setMainFrame(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
    }

    // ================= Création d'un texte =================
    private JLabel creerLabel(String texte, int alignement, Font police, Color couleur) {
        JLabel label = new JLabel(texte, alignement);
        label.setFont(police);
        label.setForeground(couleur);
        return label;
    }

    // ================= 1. Barre du haut =================
    private JPanel creerBarreDuHaut(DailyPrayerTimes horaires) {
        JPanel barre = new JPanel(new BorderLayout(20, 0));
        barre.setOpaque(false);
        barre.add(creerCoteGauche(), BorderLayout.WEST);
        barre.add(creerCentreDate(), BorderLayout.CENTER);
        barre.add(creerCoteDroit(horaires), BorderLayout.EAST);
        return barre;
    }

    /**
     * À gauche : le bouton menu, les deux drapeaux, et la météo.
     */
    private JPanel creerCoteGauche() {
        JPanel ligneMenu = new JPanel();
        ligneMenu.setLayout(new BoxLayout(ligneMenu, BoxLayout.X_AXIS));
        ligneMenu.setOpaque(false);
        ligneMenu.add(creerBoutonMenu());
        ligneMenu.add(Box.createHorizontalStrut(8));
        PanneauDessin drapeauMaroc = new PanneauDessin(Dessin.DRAPEAU_MAROC, 28, 18);
        drapeauMaroc.setToolTipText("المملكة المغربية • Royaume du Maroc");
        ligneMenu.add(drapeauMaroc);
        ligneMenu.add(Box.createHorizontalStrut(6));
        ligneMenu.add(new PanneauDessin(Dessin.DRAPEAU_PALESTINE, 28, 18));

        weatherTempLabel = creerLabel(configManager.getWeatherTemp(), SwingConstants.LEADING,
                Polices.texte(Font.BOLD, 18), Color.WHITE);
        weatherMinMaxLabel = creerLabel("  " + configManager.getWeatherMinMax(), SwingConstants.LEADING,
                Polices.texte(Font.PLAIN, 14), OR);

        JPanel ligneMeteo = new JPanel();
        ligneMeteo.setLayout(new BoxLayout(ligneMeteo, BoxLayout.X_AXIS));
        ligneMeteo.setOpaque(false);
        ligneMeteo.add(weatherTempLabel);
        ligneMeteo.add(Box.createHorizontalStrut(5));
        ligneMeteo.add(new PanneauDessin(Dessin.METEO, 24, 20));
        ligneMeteo.add(weatherMinMaxLabel);

        JPanel cote = new JPanel();
        cote.setLayout(new BoxLayout(cote, BoxLayout.Y_AXIS));
        cote.setOpaque(false);
        cote.add(ligneMenu);
        cote.add(Box.createVerticalStrut(3));
        cote.add(ligneMeteo);
        return cote;
    }

    /**
     * Le bouton menu (trois barres horizontales) qui ouvre l'administration.
     */
    private JButton creerBoutonMenu() {
        JButton bouton = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? OR : Color.WHITE); // doré quand la souris est dessus
                int largeurBarre = getWidth() - 6;
                g2.fillRoundRect(3, 4, largeurBarre, 3, 2, 2);
                g2.fillRoundRect(3, 11, largeurBarre, 3, 2, 2);
                g2.fillRoundRect(3, 18, largeurBarre, 3, 2, 2);
                g2.dispose();
            }
        };
        bouton.setPreferredSize(new Dimension(28, 26));
        bouton.setMaximumSize(new Dimension(28, 26));
        bouton.setFocusable(false);
        bouton.setBorderPainted(false);
        bouton.setContentAreaFilled(false);
        bouton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        bouton.setToolTipText(I18n.isFrench() ? "Paramètres d'administration (F12)" : "إعدادات الإدارة والتحكم (F12)");
        bouton.addActionListener(e -> {
            if (mainFrame != null) {
                mainFrame.openAdminDialog();
            }
        });
        return bouton;
    }

    /**
     * Au centre : la date (grégorienne + hégirienne) et le nom de la mosquée.
     */
    private JPanel creerCentreDate() {
        dateLineLabel = creerLabel(timeCheckService.getFormattedDateLine(), SwingConstants.CENTER,
                Polices.arabe(Font.BOLD, 26), Color.WHITE);
        dateLineLabel.setAlignmentX(0.5f);

        mosqueNameLabel = creerLabel(configManager.getMosqueName(), SwingConstants.CENTER,
                Polices.arabe(Font.BOLD, 32), OR);
        mosqueNameLabel.setAlignmentX(0.5f);

        JPanel centre = new JPanel();
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        centre.setOpaque(false);
        centre.add(dateLineLabel);
        centre.add(Box.createVerticalStrut(2));
        centre.add(mosqueNameLabel);
        return centre;
    }

    /**
     * À droite : l'heure du Chourouq (lever du soleil) et du Duha.
     */
    private JPanel creerCoteDroit(DailyPrayerTimes horaires) {
        shuruqTimeLabel = creerLabel("", SwingConstants.RIGHT, Polices.arabe(Font.BOLD, 21), OR);
        shuruqTimeLabel.setAlignmentX(1.0f);
        duhaTimeLabel = creerLabel("", SwingConstants.RIGHT, Polices.arabe(Font.BOLD, 21), OR);
        duhaTimeLabel.setAlignmentX(1.0f);
        afficherChourouqEtDuha(horaires);

        JPanel cote = new JPanel();
        cote.setLayout(new BoxLayout(cote, BoxLayout.Y_AXIS));
        cote.setOpaque(false);
        cote.add(shuruqTimeLabel);
        cote.add(Box.createVerticalStrut(2));
        cote.add(duhaTimeLabel);
        return cote;
    }

    // ================= 2. Zone de l'horloge =================
    private JPanel creerZoneHorloge() {
        LocalTime maintenant = LocalTime.now();

        // La grande horloge : heures:minutes
        clockHourMinLabel = creerLabel(maintenant.format(formatHorloge()), SwingConstants.LEADING,
                Polices.texte(Font.BOLD, 105), Color.WHITE);

        // À droite des minutes : les secondes, avec "matin / soir" dessous
        clockSecondsLabel = creerLabel(maintenant.format(FORMAT_SECONDES), SwingConstants.LEADING,
                Polices.texte(Font.BOLD, 38), Color.WHITE);
        clockAmPmLabel = creerLabel(TimeCheckService.getAmPmLabel(maintenant), SwingConstants.LEADING,
                Polices.arabe(Font.BOLD, 24), OR);

        JPanel secondesEtAmPm = new JPanel();
        secondesEtAmPm.setLayout(new BoxLayout(secondesEtAmPm, BoxLayout.Y_AXIS));
        secondesEtAmPm.setOpaque(false);
        secondesEtAmPm.add(Box.createVerticalGlue());
        secondesEtAmPm.add(clockSecondsLabel);
        secondesEtAmPm.add(clockAmPmLabel);
        secondesEtAmPm.add(Box.createVerticalGlue());

        JPanel horloge = new JPanel();
        horloge.setLayout(new BoxLayout(horloge, BoxLayout.X_AXIS));
        horloge.setOpaque(false);
        horloge.add(Box.createHorizontalGlue());
        horloge.add(clockHourMinLabel);
        horloge.add(Box.createHorizontalStrut(14));
        horloge.add(secondesEtAmPm);
        horloge.add(Box.createHorizontalGlue());

        // L'emblème à gauche, l'horloge au centre, le compte à rebours à droite
        JPanel zone = new JPanel(new BorderLayout(15, 0));
        zone.setOpaque(false);
        zone.setPreferredSize(new Dimension(1000, 150));
        zone.add(new PanneauDessin(Dessin.MOSQUEE, 150, 150), BorderLayout.WEST);
        zone.add(horloge, BorderLayout.CENTER);
        zone.add(creerCompteARebours(), BorderLayout.EAST);
        return zone;
    }

    /**
     * Le cercle doré avec le temps restant avant le prochain événement (ex : 0:24).
     */
    private JPanel creerCompteARebours() {
        countdownTimeLabel = creerLabel("0:24", SwingConstants.CENTER, Polices.texte(Font.BOLD, 46), Color.WHITE);
        countdownTimeLabel.setAlignmentX(0.5f);
        countdownTargetLabel = creerLabel("المتبقي لشروق", SwingConstants.CENTER, Polices.arabe(Font.BOLD, 19), OR);
        countdownTargetLabel.setAlignmentX(0.5f);

        JPanel cercle = new PanneauDessin(Dessin.CERCLE_DORE, 150, 150);
        cercle.setLayout(new BoxLayout(cercle, BoxLayout.Y_AXIS));
        cercle.add(Box.createVerticalGlue());
        cercle.add(countdownTimeLabel);
        cercle.add(countdownTargetLabel);
        cercle.add(Box.createVerticalGlue());
        return cercle;
    }

    // ================= 3. Versets coraniques (rotation automatique) =================
    private JPanel creerVerset() {
        quranVerseLabel = creerLabel("", SwingConstants.CENTER,
                Polices.arabe(Font.BOLD, 36), new Color(250, 225, 135));
        chargerVersetsCoraniques(configManager.getQuranVerse());

        int delaiMs = Math.max(3, configManager.getRotationSeconds()) * 1000;
        verseRotationTimer = new Timer(delaiMs, e -> afficherVersetSuivant());
        verseRotationTimer.start();

        JPanel zone = new JPanel(new BorderLayout());
        zone.setOpaque(false);
        zone.add(quranVerseLabel, BorderLayout.CENTER);
        return zone;
    }

    private void chargerVersetsCoraniques(String rawVerses) {
        quranVerses.clear();
        if (rawVerses != null) {
            for (String morceau : rawVerses.split("\\|")) {
                String verset = morceau.trim();
                if (!verset.isEmpty()) {
                    quranVerses.add(verset);
                }
            }
        }
        if (quranVerses.isEmpty()) {
            quranVerses.add("﴿ إِنَّ ٱلصَّلَوٰةَ كَانَتْ عَلَى ٱلْمُؤْمِنِينَ كِتَٰبًا مَّوْقُوتًا ﴾");
        }
        currentVerseIndex = 0;
        quranVerseLabel.setText(quranVerses.get(0));
    }

    private void afficherVersetSuivant() {
        if (!quranVerses.isEmpty()) {
            currentVerseIndex = (currentVerseIndex + 1) % quranVerses.size();
            quranVerseLabel.setText(quranVerses.get(currentVerseIndex));
        }
    }

    // ================= 4. Les 5 cartes de prière =================
    private JPanel creerCartesDePriere(DailyPrayerTimes horaires) {
        JPanel grille = new JPanel(new GridLayout(1, 5, 20, 0));
        grille.setOpaque(false);

        for (String prayerName : DailyPrayerTimes.FIVE_PRAYERS_RTL) {
            PrayerCardPanel carte = new PrayerCardPanel(prayerName, horaires.getTime(prayerName),
                    configManager.getIqamaMinutes(prayerName));
            cardMap.put(prayerName.toLowerCase(), carte);
            grille.add(carte);
        }
        return grille;
    }

    // ================= 5. Bandeau d'annonces & invocations =================
    private JPanel creerBandeauAnnonces() {
        ticker = new AnnouncementTicker(configManager.getAnnouncementText(), configManager.getRotationSeconds());

        JPanel zone = new JPanel(new BorderLayout());
        zone.setOpaque(false);
        zone.setBorder(new EmptyBorder(6, 0, 4, 0));
        zone.add(ticker, BorderLayout.CENTER);
        return zone;
    }

    // ================= Mises à jour =================

    private DateTimeFormatter formatHorloge() {
        return configManager.isClock24h() ? FORMAT_24H : FORMAT_12H;
    }

    /**
     * Appelée toutes les 500 ms : met à jour l'horloge, le compte à rebours, la date
     * et la carte de la prochaine prière.
     */
    private void updateClockAndWidgets() {
        LocalTime maintenant = LocalTime.now();

        clockHourMinLabel.setText(maintenant.format(formatHorloge()));
        clockSecondsLabel.setText(maintenant.format(FORMAT_SECONDES));
        clockAmPmLabel.setText(TimeCheckService.getAmPmLabel(maintenant));

        TimeCheckService.NextEventInfo prochain = timeCheckService.getNextEvent(maintenant);
        long secondes = Math.max(0, prochain.remainingSeconds);
        countdownTimeLabel.setText(String.format("%d:%02d", secondes / 3600, (secondes % 3600) / 60));
        countdownTargetLabel.setText(prochain.label);

        dateLineLabel.setText(timeCheckService.getFormattedDateLine());

        // Nouveau jour (ou nouveau fichier CSV) : on met à jour les horaires des cartes
        DailyPrayerTimes horaires = timeCheckService.getTodayTimes();
        if (horaires != horairesAffiches) {
            updatePrayerTimes(horaires);
        }
        highlightNextPrayer(timeCheckService.getCurrentNextPrayer());
    }

    /**
     * Met en valeur la carte de la prochaine prière (les autres redeviennent normales).
     */
    public void highlightNextPrayer(String nextPrayerName) {
        for (Map.Entry<String, PrayerCardPanel> entree : cardMap.entrySet()) {
            boolean estLaProchaine = entree.getKey().equalsIgnoreCase(nextPrayerName);
            entree.getValue().setHighlighted(estLaProchaine);
        }
    }

    /**
     * Affiche de nouveaux horaires sur les 5 cartes et en haut à droite.
     */
    public void updatePrayerTimes(DailyPrayerTimes times) {
        horairesAffiches = times;
        for (String prayerName : DailyPrayerTimes.MANDATORY_NAMES) {
            PrayerCardPanel carte = cardMap.get(prayerName.toLowerCase());
            carte.setPrayerTime(times.getTime(prayerName));
            carte.setIqamaMinutes(configManager.getIqamaMinutes(prayerName));
        }
        afficherChourouqEtDuha(times);
    }

    private void afficherChourouqEtDuha(DailyPrayerTimes horaires) {
        String prefixeChourouq = I18n.isFrench() ? "Shuruq " : "الشروق ";
        String prefixeDuha = I18n.isFrench() ? "Duha " : "الضحى ";
        shuruqTimeLabel.setText(prefixeChourouq + horaires.getChourouq().format(FORMAT_24H));
        duhaTimeLabel.setText(prefixeDuha + horaires.getDuha(configManager.getDuhaOffset()).format(FORMAT_24H));
    }

    /**
     * Relit les paramètres (après un enregistrement dans l'administration) et met l'écran à jour.
     */
    public void reloadUI() {
        mosqueNameLabel.setText(configManager.getMosqueName());
        chargerVersetsCoraniques(configManager.getQuranVerse());
        int dureeRotationSec = configManager.getRotationSeconds();
        if (verseRotationTimer != null) {
            int delaiMs = Math.max(3, dureeRotationSec) * 1000;
            verseRotationTimer.setDelay(delaiMs);
            verseRotationTimer.setInitialDelay(delaiMs);
            verseRotationTimer.restart();
        }
        weatherTempLabel.setText(configManager.getWeatherTemp());
        weatherMinMaxLabel.setText("  " + configManager.getWeatherMinMax());
        ticker.setAnnouncementText(configManager.getAnnouncementText());
        ticker.setIntervalSeconds(dureeRotationSec);

        updatePrayerTimes(timeCheckService.getTodayTimes());
        revalidate();
        repaint();
    }

    // ================= Fond =================
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setPaint(new GradientPaint(0, 0, FOND_HAUT, 0, getHeight(), FOND_BAS)); // dégradé rouge
        g2.fillRect(0, 0, getWidth(), getHeight());
        PanneauDessin.dessinerFondArabesque(g2, getWidth(), getHeight());          // motif discret par-dessus

        g2.dispose();
    }
}
