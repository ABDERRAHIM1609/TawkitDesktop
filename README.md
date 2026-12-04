# Tawkit Desktop (Java Swing)
Système d'affichage dynamique pour mosquées conforme au **Cahier des Charges & Répartition des Tâches**.

Le code est volontairement écrit en **Java simple** : des classes, des petites méthodes, des boucles et des `if`,
et des commentaires en français qui expliquent chaque étape.

---

## 🕌 1. Cycle de Fonctionnement (Machine à États)

L'application fonctionne en boucle continue hors-ligne selon 4 étapes strictes :

1. **ÉTAT INITIAL (`DASHBOARD`)** :
   - Affichage plein écran haute lisibilité (téléviseurs de la mosquée).
   - Horloge numérique temps réel (24 h ou 12 h, au choix dans l'administration).
   - Nom de la mosquée paramétrable, verset coranique et météo.
   - Double date synchronisée : **Grégorienne** et **Hégirienne** (avec décalage manuel réglable de -2 à +2 jours).
   - Bandeau d'annonces de la mosquée et hadiths alternant toutes les 30 secondes (`AnnouncementTicker`).
   - 5 cartes arrondies (*Fajr, Dohr, Asr, Maghrib, Icha*) avec surbrillance dorée de la **prochaine prière** ;
     les horaires du *Chourouq* et du *Duha* sont affichés en haut à droite.
   - Interface bilingue : **arabe** ou **français** (choix dans l'administration).

2. **ÉTAT ADHAN (`ADHAN_PLAYING`)** :
   - Dès que l'horloge atteint l'heure d'une des 5 prières obligatoires (dans les 5 premières secondes de la minute de la prière,
     et une seule fois par jour et par prière), l'audio de l'Adhan (`adhan.wav`) se lance automatiquement via `AdhanAudioPlayer`.

3. **ÉTAT ATTENTE IQAMA (`BLACK_SCREEN`)** :
   - Dès la fin de la piste audio de l'Adhan (`LineEvent.Type.STOP`), l'interface bascule instantanément sur un **fond 100% noir** pour préserver la sérénité et ne pas éblouir les fidèles.
   - Décompte discret du temps d'attente avant la prière (durée configurable par prière).
   - Indicateur sobre `● Microphone en écoute`.
   - Activation du microphone en arrière-plan (`IqamaVoiceDetector`) pour écouter la salle.

4. **RETOUR AU DASHBOARD** :
   - **Condition A (Prioritaire)** : Détection vocale au micro (niveau sonore soutenu pendant quelques secondes lors de l'annonce de l'Iqama) ➔ arrêt immédiat du minuteur, coupure du micro et retour instantané au `DASHBOARD`.
   - **Condition B (Secours)** : Le minuteur atteint `00:00` sans détection de voix ➔ coupure du micro et retour automatique au `DASHBOARD`.
   - **Condition C (Manuelle)** : Clic sur le bouton de l'écran noir, ou touche `Espace` / `Entrée`.

---

## 📁 2. Arborescence du Projet & Répartition par Membre

```
TawkitDesktop/
├── config/
│   └── tawkit_config.properties          (Paramètres persistés, généré automatiquement)
├── resources/
│   ├── horaires/
│   │   ├── horaires_casablanca.csv       (Horaires annuels 366 jours, une ville par fichier :
│   │   ├── horaires_rabat.csv             Casablanca, Rabat, Fès, Marrakech, Tanger, Agadir, Oujda)
│   │   ├── ...
│   │   └── horaires_ville.csv            (Calendrier général du Maroc)
│   └── audio/
│       └── adhan.wav                     (Son d'appel à la prière)
├── lib/
│   └── flatlaf.jar                       (Thème sombre FlatLaf)
├── src/
│   └── com/tawkit/
│       ├── Main.java                     (Point d'entrée principal & câblage)
│       ├── TestIntegration.java          (Suite de tests unitaires & d'intégration)
│       ├── model/                        --> [MEMBRE 1 : Moteur Temporel & Config]
│       │   ├── ConfigManager.java        (Gestion des propriétés clés/valeurs)
│       │   ├── I18n.java                 (Textes en arabe et en français)
│       │   ├── DailyPrayerTimes.java     (Structure des 6 horaires du jour)
│       │   ├── CsvScheduleLoader.java    (Lecteur CSV 366 jours en UTF-8)
│       │   └── TimeCheckService.java     (Vérification continue & calendrier Hégirien)
│       ├── view/                         --> [MEMBRE 2 : Interface Graphique TV]
│       │   ├── MainFrame.java            (Conteneur plein écran CardLayout & raccourcis)
│       │   ├── DashboardPanel.java       (Tableau de bord haute lisibilité)
│       │   ├── PrayerCardPanel.java      (Cartes arrondies avec Graphics2D & surbrillance)
│       │   ├── BlackScreenPanel.java     (Écran noir de recueillement avec compte à rebours)
│       │   ├── AnnouncementTicker.java   (Bandeau tournant d'annonces toutes les 30s)
│       │   ├── PanneauDessin.java        (Petits dessins : drapeaux, météo, mosquée, motif de fond)
│       │   └── Polices.java              (Les deux polices du programme : arabe et texte)
│       └── controller/                   --> [MEMBRE 3 : Audio, Micro & Administration]
│           ├── AdminDialog.java          (Panneau de réglage en 4 onglets, arabe / français)
│           ├── AdhanAudioPlayer.java     (Lecteur audio Clip avec LineListener STOP)
│           ├── IqamaVoiceDetector.java   (Capture micro 16kHz Mono & calcul RMS)
│           └── PrayerStateController.java(Orchestrateur de la machine à états)
├── build.bat                             (Script de compilation et création du JAR)
└── run.bat                               (Script de lancement)
```

---

## 🤝 3. Contrat d'Intégration Respecté

Tout est relié dans `Main.java` : on crée les objets, puis `mainFrame.setPrayerStateController(...)` et
`timeCheckService.setStateController(...)` leur font connaître le contrôleur.

| Qui appelle ? | Méthode appelée | Quand ? |
| :--- | :--- | :--- |
| **Membre 2** (`DashboardPanel`) | `timeCheckService.getTodayTimes()` / `getCurrentNextPrayer()` / `getNextEvent(...)` (*Membre 1*) | Toutes les 500 ms, pour l'horloge, le compte à rebours, la date et les 5 cartes (y compris après minuit). |
| **Membre 1** (`TimeCheckService`) | `stateController.startAdhanSequence("Dohr")` (*Membre 3*) | Dès que l'horloge atteint l'heure d'une prière obligatoire. |
| **Membre 3** (`PrayerStateController`) | `mainFrame.showBlackScreen()` puis `mainFrame.showDashboard()` (*Membre 2*) | À la fin de l'Adhan, puis dès détection vocale au micro, fin de minuteur ou déclenchement manuel. |
| **Membre 2** (`BlackScreenPanel`) | `stateController.finishIqamaWaiting()` (*Membre 3*) | Clic sur le bouton de l'écran noir, ou touche `Espace` / `Entrée`. |
| **Membre 3** (`AdminDialog`) | `configManager.save()` (*Membre 1*) puis `mainFrame.reloadUI()` (*Membre 2*) | Lorsque l'administrateur valide le formulaire de configuration. |

---

## ⌨️ 4. Raccourcis Clavier & Utilisation

- **`F12`** (ou clic sur le bouton menu **☰** en haut à gauche) : Ouvre la fenêtre d'administration en 4 onglets.
  La langue (arabe / français) se choisit en haut de cette fenêtre :
  - **Onglet 1 (Mosquée & annonces)** : Nom de la mosquée, verset coranique, météo, et textes du bandeau d'annonces (avec des annonces prêtes à ajouter).
  - **Onglet 2 (Horaires & calendrier)** : Choix de la ville (fichier CSV dans `resources/horaires/`), décalage hégirien (-2 à +2), délai du Duha, format de l'horloge (24 h / 12 h).
  - **Onglet 3 (Minuteurs d'Iqama)** : Réglage précis (en minutes) du temps d'attente pour chacune des 5 prières.
  - **Onglet 4 (Microphone & audio)** : Écoute de l'Adhan, activation/désactivation de la détection vocale, curseur de seuil, vumètre en direct pour tester le micro de la mosquée.
  - **Bouton `Simuler Adhan & Iqama`** : Permet de tester instantanément le cycle complet à tout moment sans attendre l'heure d'une prière.
- **`Espace` / `Entrée`** (pendant l'écran noir) : Termine l'attente de l'Iqama et revient au tableau de bord.
- **`F11`** : Bascule entre le mode plein écran et le mode fenêtré (idéal pour le développement et la mise au point).
- **`ÉCHAP`** : Quitter l'application (après confirmation).

---

## 🚀 5. Compilation et Lancement

### Prérequis
- Java SE JDK 17 ou supérieur.

### Compilation
Exécutez dans un terminal ou par double-clic :
```cmd
build.bat
```
Cela produit l'archive exécutable `TawkitDesktop.jar`.

### Exécution
```cmd
run.bat
```
ou directement :
```cmd
java -jar TawkitDesktop.jar
```

### Exécution des tests d'intégration
```cmd
java -cp "bin;lib\flatlaf.jar" -ea com.tawkit.TestIntegration
```

---

## 📖 6. Par où commencer à lire le code ?

1. **`Main.java`** : crée tous les objets et les relie entre eux (c'est la « carte » du programme).
2. **`TimeCheckService.java`** : une minuterie qui regarde l'heure chaque seconde et prévient le contrôleur quand une prière arrive.
3. **`PrayerStateController.java`** : la machine à états (`DASHBOARD` → `ADHAN_PLAYING` → `BLACK_SCREEN` → `DASHBOARD`).
4. **`MainFrame.java`** : la fenêtre, qui montre soit le tableau de bord, soit l'écran noir.
5. **`DashboardPanel.java`** : l'écran principal, construit morceau par morceau (barre du haut, horloge, cartes de prière…).
6. **`AdminDialog.java`** : la fenêtre de réglages ; chaque onglet est une méthode `buildTab...`, et `saveAndApply()` enregistre tout.
