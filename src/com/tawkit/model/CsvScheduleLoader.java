package com.tawkit.model;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Lit les fichiers d'horaires de prière au format CSV (annuel 366 jours) OU au format XML (annuel ou mensuel).
 *
 * - Format CSV :  Mois;Jour;Fajr;Chourouq;Dohr;Asr;Maghrib;Icha
 *   Exemple    :  1;1;06:14;07:34;12:50;15:31;17:41;19:11
 *
 * - Format XML :  Détecte automatiquement les balises ou attributs des jours et des 6 prières
 *                 (ex: <day date="2026-12-23" fajr="06:55" .../> ou sous-balises <fajr>, <dohr>, etc.).
 */
public class CsvScheduleLoader {

    private static final Pattern MOTIF_HEURE = Pattern.compile("(\\d{1,2})[:hH](\\d{2})");

    // Les horaires de chaque jour, rangés par date (mois + jour)
    private final Map<MonthDay, DailyPrayerTimes> horaires = new HashMap<>();

    public CsvScheduleLoader(File scheduleFile) {
        loadFromFile(scheduleFile);
    }

    /**
     * Charge un fichier d'horaires (.csv ou .xml) et remplit la table "horaires".
     */
    public void loadFromFile(File scheduleFile) {
        horaires.clear();

        if (scheduleFile == null || !scheduleFile.exists()) {
            System.err.println("[CsvScheduleLoader] Fichier introuvable : " + scheduleFile);
            return;
        }

        if (scheduleFile.getName().toLowerCase().endsWith(".xml")) {
            chargerDepuisXml(scheduleFile);
        } else {
            chargerDepuisCsv(scheduleFile);
        }
    }

    // ================= 1. Lecture CSV =================

    private void chargerDepuisCsv(File csvFile) {
        try (BufferedReader reader = new BufferedReader(new FileReader(csvFile, StandardCharsets.UTF_8))) {
            String ligne;
            int numeroLigne = 0;
            while ((ligne = reader.readLine()) != null) {
                numeroLigne++;
                ligne = ligne.trim();

                boolean ligneVide = ligne.isEmpty() || ligne.startsWith("#");
                boolean entete = (numeroLigne == 1 && ligne.toLowerCase().contains("mois"));
                if (ligneVide || entete) {
                    continue;
                }

                lireLigneCsv(ligne, numeroLigne);
            }
        } catch (IOException e) {
            System.err.println("[CsvScheduleLoader] Erreur de lecture CSV : " + e.getMessage());
        }
    }

    private void lireLigneCsv(String ligne, int numeroLigne) {
        String[] parts = ligne.split("[;,\\t]");
        if (parts.length < 8) {
            return;
        }

        try {
            int mois = Integer.parseInt(parts[0].trim());
            int jour = Integer.parseInt(parts[1].trim());

            DailyPrayerTimes jourPrieres = new DailyPrayerTimes(
                    lireHeure(parts[2]), lireHeure(parts[3]), lireHeure(parts[4]),
                    lireHeure(parts[5]), lireHeure(parts[6]), lireHeure(parts[7]));

            horaires.put(MonthDay.of(mois, jour), jourPrieres);
        } catch (Exception e) {
            System.err.println("[CsvScheduleLoader] Ligne CSV ignorée L" + numeroLigne + " : " + ligne);
        }
    }

    // ================= 2. Lecture XML (DOM standard Java) =================

    private void chargerDepuisXml(File xmlFile) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Sécurité XML standard : désactiver les entités externes (XXE)
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlFile);
            doc.getDocumentElement().normalize();

            // Mois par défaut si le fichier XML est un calendrier mensuel (sans colonne "mois" sur chaque ligne)
            int moisParDefaut = extraireMoisGlobalXml(doc.getDocumentElement());

            NodeList tousLesElements = doc.getElementsByTagName("*");
            int jourSequentiel = 0;

            for (int i = 0; i < tousLesElements.getLength(); i++) {
                Node noeud = tousLesElements.item(i);
                if (noeud.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                Element elem = (Element) noeud;

                // On vérifie si cet élément XML représente directement un jour de prière (6 horaires présents)
                Map<String, String> champs = lireChampsDirectsElement(elem);
                LocalTime fajr = chercherHeure(champs, "fajr", "sobh", "sobhi", "subh", "imsak");
                LocalTime chourouq = chercherHeure(champs, "chourouq", "shuruq", "sunrise", "chorok", "chourok", "shorouk", "lever");
                LocalTime dohr = chercherHeure(champs, "dohr", "dhuhr", "duhr", "zuhr", "midi");
                LocalTime asr = chercherHeure(champs, "asr", "asser");
                LocalTime maghrib = chercherHeure(champs, "maghrib", "maghreb", "sunset", "maghrib_time");
                LocalTime icha = chercherHeure(champs, "icha", "isha", "ichaa", "ishaa");

                if (fajr == null || dohr == null || asr == null || maghrib == null || icha == null) {
                    continue; // ce n'est pas un noeud "jour"
                }
                if (chourouq == null) {
                    chourouq = fajr.plusMinutes(80); // secours si un XML n'inclut pas Chourouq
                }

                jourSequentiel++;
                MonthDay dateJour = extraireDateJourXml(elem, champs, moisParDefaut, jourSequentiel);
                if (dateJour != null) {
                    horaires.put(dateJour, new DailyPrayerTimes(fajr, chourouq, dohr, asr, maghrib, icha));
                }
            }
            System.out.println("[CsvScheduleLoader] Fichier XML chargé (" + horaires.size() + " jours) : " + xmlFile.getName());
        } catch (Exception e) {
            System.err.println("[CsvScheduleLoader] Erreur de lecture XML (" + xmlFile.getName() + ") : " + e.getMessage());
        }
    }

    /**
     * Récupère les attributs ET les sous-balises simples d'un élément XML sous forme clé (minuscule) -> valeur.
     */
    private Map<String, String> lireChampsDirectsElement(Element elem) {
        Map<String, String> champs = new HashMap<>();

        NamedNodeMap attributs = elem.getAttributes();
        if (attributs != null) {
            for (int i = 0; i < attributs.getLength(); i++) {
                Node attr = attributs.item(i);
                champs.put(attr.getNodeName().trim().toLowerCase(), attr.getNodeValue().trim());
            }
        }

        NodeList enfants = elem.getChildNodes();
        for (int i = 0; i < enfants.getLength(); i++) {
            Node enfant = enfants.item(i);
            if (enfant.getNodeType() == Node.ELEMENT_NODE && !aDesSousElements((Element) enfant)) {
                String cle = enfant.getNodeName().trim().toLowerCase();
                String val = enfant.getTextContent().trim();
                if (!val.isEmpty()) {
                    champs.put(cle, val);
                }
            }
        }
        return champs;
    }

    private boolean aDesSousElements(Element elem) {
        NodeList enfants = elem.getChildNodes();
        for (int i = 0; i < enfants.getLength(); i++) {
            if (enfants.item(i).getNodeType() == Node.ELEMENT_NODE) {
                return true;
            }
        }
        return false;
    }

    private int extraireMoisGlobalXml(Element racine) {
        int moisCourant = LocalDate.now().getMonthValue();
        if (racine == null) {
            return moisCourant;
        }
        for (String attr : new String[] { "mois", "month", "m" }) {
            String val = racine.getAttribute(attr);
            if (val != null && !val.isEmpty()) {
                try {
                    int m = Integer.parseInt(val.trim());
                    if (m >= 1 && m <= 12) {
                        return m;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return moisCourant;
    }

    /**
     * Détermine le (Mois, Jour) d'une entrée XML :
     *  - soit via un champ "date" (ex: "2026-12-23", "23/12/2026", "23-12"),
     *  - soit via des champs séparés "mois"/"month" (ou noeud parent <month number="12">) et "jour"/"day",
     *  - soit par numérotation séquentielle dans le mois en cours.
     */
    private MonthDay extraireDateJourXml(Element elem, Map<String, String> champs, int moisParDefaut, int jourSequentiel) {
        // 1. Champ date complet ("2026-12-23" ou "23/12/2026")
        for (String cleDate : new String[] { "date", "full_date", "gregorian" }) {
            String texteDate = champs.get(cleDate);
            if (texteDate != null && !texteDate.isEmpty()) {
                String[] morceaux = texteDate.trim().split("[-/.\\s]+");
                try {
                    if (morceaux.length >= 3) {
                        if (morceaux[0].length() == 4) { // YYYY-MM-DD
                            return MonthDay.of(Integer.parseInt(morceaux[1]), Integer.parseInt(morceaux[2]));
                        } else {                         // DD/MM/YYYY
                            return MonthDay.of(Integer.parseInt(morceaux[1]), Integer.parseInt(morceaux[0]));
                        }
                    } else if (morceaux.length == 2) {   // DD/MM
                        int a = Integer.parseInt(morceaux[0]);
                        int b = Integer.parseInt(morceaux[1]);
                        return (b <= 12) ? MonthDay.of(b, a) : MonthDay.of(a, b);
                    }
                } catch (Exception ignored) {
                }
            }
        }

        // 2. Mois explicite sur l'élément ou sur son élément parent (<mois num="12">)
        int mois = moisParDefaut;
        for (String cleMois : new String[] { "mois", "month", "m" }) {
            if (champs.containsKey(cleMois)) {
                try {
                    mois = Integer.parseInt(champs.get(cleMois).replaceAll("[^0-9]", ""));
                    break;
                } catch (Exception ignored) {
                }
            }
        }
        Node parent = elem.getParentNode();
        if (parent != null && parent.getNodeType() == Node.ELEMENT_NODE) {
            Element elemParent = (Element) parent;
            for (String attrParent : new String[] { "mois", "month", "num", "number", "id", "index" }) {
                String val = elemParent.getAttribute(attrParent);
                if (val != null && !val.isEmpty() && elemParent.getTagName().toLowerCase().contains("mo")) {
                    try {
                        int m = Integer.parseInt(val.trim());
                        if (m >= 1 && m <= 12) {
                            mois = m;
                            break;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        // 3. Jour du mois
        int jour = jourSequentiel;
        for (String cleJour : new String[] { "jour", "day", "d", "num", "id" }) {
            if (champs.containsKey(cleJour)) {
                try {
                    jour = Integer.parseInt(champs.get(cleJour).replaceAll("[^0-9]", ""));
                    break;
                } catch (Exception ignored) {
                }
            }
        }

        try {
            return MonthDay.of(mois, jour);
        } catch (DateTimeException e) {
            return null;
        }
    }

    private LocalTime chercherHeure(Map<String, String> champs, String... nomsPossibles) {
        for (String nom : nomsPossibles) {
            String valeur = champs.get(nom);
            if (valeur != null && !valeur.isEmpty()) {
                try {
                    return lireHeure(valeur);
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    /**
     * Transforme un texte comme "6:13", "06:13", "06:13:00" ou "06h13" en LocalTime.
     */
    private LocalTime lireHeure(String texte) {
        Matcher m = MOTIF_HEURE.matcher(texte.trim());
        if (m.find()) {
            int heures = Integer.parseInt(m.group(1));
            int minutes = Integer.parseInt(m.group(2));
            return LocalTime.of(heures, minutes);
        }
        return LocalTime.parse(texte.trim());
    }

    public DailyPrayerTimes getTodaySchedule() {
        return getScheduleForDate(LocalDate.now());
    }

    /**
     * Retourne les horaires d'une date. Si la date n'est pas dans le fichier,
     * on utilise le 28 février pour le 29 février, sinon le jour le plus proche ou des horaires par défaut.
     */
    public DailyPrayerTimes getScheduleForDate(LocalDate date) {
        DailyPrayerTimes resultat = horaires.get(MonthDay.from(date));

        if (resultat == null && date.getMonthValue() == 2 && date.getDayOfMonth() == 29) {
            resultat = horaires.get(MonthDay.of(2, 28));
        }
        if (resultat == null && !horaires.isEmpty()) {
            // Si c'est un fichier mensuel testé un autre mois, on prend le même numéro de jour disponible
            for (Map.Entry<MonthDay, DailyPrayerTimes> entree : horaires.entrySet()) {
                if (entree.getKey().getDayOfMonth() == date.getDayOfMonth()) {
                    return entree.getValue();
                }
            }
            return horaires.values().iterator().next();
        }
        if (resultat == null) {
            resultat = new DailyPrayerTimes(LocalTime.of(6, 30), LocalTime.of(8, 15), LocalTime.of(12, 45),
                    LocalTime.of(15, 0), LocalTime.of(17, 15), LocalTime.of(19, 0));
        }
        return resultat;
    }

    /**
     * Nombre de jours chargés depuis le fichier (366 pour un fichier annuel complet).
     */
    public int getLoadedDaysCount() {
        return horaires.size();
    }
}
