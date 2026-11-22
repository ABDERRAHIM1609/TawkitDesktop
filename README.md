# Tawkit Desktop (Java Swing)
Système d'affichage dynamique pour mosquées conforme au **Cahier des Charges & Répartition des Tâches**.

---

## 🕌 1. Cycle de Fonctionnement (Machine à États)

L'application fonctionne en boucle continue hors-ligne selon 4 étapes strictes :

1. **ÉTAT INITIAL (`DASHBOARD`)** :
   - Affichage plein écran haute lisibilité (téléviseurs de la mosquée).
   - Horloge numérique temps réel (`HH:mm:ss`).
   - Nom de la mosquée paramétrable.
   - Double date synchronisée : **Grégorienne** et **Hégirienne** (avec décalage manuel réglable de -2 à +2 jours).
   - Bandeau défilant d'annonces de la mosquée et hadiths alternant toutes les 30 secondes (`AnnouncementTicker`).
   - Grille `GridLayout(1, 6, 15, 0)` affichant les 6 horaires du jour (*Fajr, Chourouq, Dohr, Asr, Maghrib, Icha*), avec surbrillance dorée de la **prochaine prière**.

2. **ÉTAT ADHAN (`ADHAN_PLAYING`)** :
   - Dès que l'horloge atteint l'heure exacte d'une des 5 prières obligatoires à la seconde `00`, l'audio de l'Adhan (`adhan.wav`) se lance automatiquement via `AdhanAudioPlayer`.

3. **ÉTAT ATTENTE IQAMA (`BLACK_SCREEN`)** :
   - Dès la fin de la piste audio de l'Adhan (`LineEvent.Type.STOP`), l'interface bascule instantanément sur un **fond 100% noir** pour préserver la sérénité et ne pas éblouir les fidèles.
   - Décompte discret du temps d'attente avant la prière : `Attente Iqama : MM:SS` (durée configurable par prière).
   - Indicateur sobre `● Micro actif`.
   - Activation du microphone en arrière-plan (`IqamaVoiceDetector`) pour écouter la salle.

4. **RETOUR AU DASHBOARD** :
   - **Condition A (Prioritaire)** : Détection vocale au micro (seuil RMS soutenu pendant ~2,5 secondes lors de l'annonce de l'Iqama) ➔ arrêt immédiat du minuteur, coupure du micro et retour instantané au `DASHBOARD`.
   - **Condition B (Secours)** : Le minuteur atteint `00:00` sans détection de voix ➔ coupure du micro et retour automatique au `DASHBOARD`.

---

## 📁 2. Arborescence du Projet & Répartition par Membre

```
TawkitDesktop/
├── config/
│   └── tawkit_config.properties          (Paramètres persistés, généré automatiquement)
├── resources/
│   ├── horaires/
│   │   ├── horaires_ville.csv            (Horaires annuels 366 jours pour Paris / Europe)
│   │   └── horaires_casablanca.csv       (Horaires annuels alternatifs)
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
│       │   ├── DailyPrayerTimes.java     (Structure des 6 horaires du jour)
│       │   ├── CsvScheduleLoader.java    (Lecteur CSV 366 jours en UTF-8)
│       │   └── TimeCheckService.java     (Vérification continue & calendrier Hégirien)
│       ├── view/                         --> [MEMBRE 2 : Interface Graphique TV]
│       │   ├── MainFrame.java            (Conteneur plein écran CardLayout & raccourcis)
│       │   ├── DashboardPanel.java       (Tableau de bord haute lisibilité)
│       │   ├── PrayerCardPanel.java      (Cartes arrondies avec Graphics2D & surbrillance)
│       │   ├── BlackScreenPanel.java     (Écran noir de recueillement avec compte à rebours)
│       │   └── AnnouncementTicker.java   (Bandeau tournant d'annonces toutes les 30s)
│       └── controller/                   --> [MEMBRE 3 : Audio, Micro & Administration]
│           ├── AdminDialog.java          (Panneau de réglage en 3 onglets)
│           ├── AdhanAudioPlayer.java     (Lecteur audio Clip avec LineListener STOP)
│           ├── IqamaVoiceDetector.java   (Capture micro 16kHz Mono & calcul RMS)
│           └── PrayerStateController.java(Orchestrateur de la machine à états)
├── build.bat                             (Script de compilation et création du JAR)
└── run.bat                               (Script de lancement)
```

---

## 🤝 3. Contrat d'Intégration Respecté

| Qui appelle ? | Méthode appelée | Quand ? |
| :--- | :--- | :--- |
| **Membre 2** (`MainFrame`) | `timeCheckService.getTodayTimes()` (*Membre 1*) | Au démarrage et à minuit pour actualiser les 6 cartes. |
| **Membre 1** (`TimeCheckService`) | `stateController.startAdhanSequence("dohr")` (*Membre 3*) | Dès que l'horloge atteint l'heure exacte d'une prière obligatoire. |
| **Membre 3** (`PrayerStateController`) | `mainFrame.showBlackScreen()` puis `mainFrame.showDashboard()` (*Membre 2*) | À la fin de l'Adhan, puis dès détection vocale au micro ou fin de minuteur. |
| **Membre 3** (`AdminDialog`) | `configManager.save()` (*Membre 1*) puis `mainFrame.reloadUI()` (*Membre 2*) | Lorsque l'administrateur valide le formulaire de configuration. |

---

## ⌨️ 4. Raccourcis Clavier & Utilisation

- **`F12`** (ou clic sur l'icône **⚙** discrète en haut à droite) : Ouvre la fenêtre d'administration en 3 onglets :
  - **Onglet 1 (Mosquée & Ville)** : Nom de la mosquée, choix du fichier CSV dans `resources/horaires/`, décalage hégirien (-2 à +2), et textes du bandeau d'annonces.
  - **Onglet 2 (Minuteurs d'Iqama)** : Réglage précis (en minutes) du temps d'attente pour chacune des 5 prières.
  - **Onglet 3 (Microphone & Calibrage)** : Activation/désactivation de la détection vocale, curseur de seuil RMS, vumètre en direct pour tester le micro de la mosquée.
  - **Bouton `▶ Simuler Adhan maintenant`** : Permet de tester instantanément le cycle complet à tout moment sans attendre l'heure d'une prière.
- **`F11`** : Bascule entre le mode plein écran exclusif et le mode fenêtré (idéal pour le développement et la mise au point).
- **`ÉCHAP`** : Quitter proprement l'application.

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
