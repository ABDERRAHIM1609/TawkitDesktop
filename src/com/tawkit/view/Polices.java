package com.tawkit.view;

import java.awt.Font;

/**
 * Les deux polices (types de lettres) utilisées dans tout le programme :
 *  - une police arabe calligraphique, pour les textes arabes
 *  - une police moderne, pour les chiffres et le texte latin
 *
 * Utilisation :  label.setFont(Polices.arabe(Font.BOLD, 26));
 */
public class Polices {

    private static final String POLICE_ARABE = "Traditional Arabic";
    private static final String POLICE_TEXTE = "Segoe UI";

    public static Font arabe(int style, int taille) {
        return new Font(POLICE_ARABE, style, taille);
    }

    public static Font texte(int style, int taille) {
        return new Font(POLICE_TEXTE, style, taille);
    }
}
