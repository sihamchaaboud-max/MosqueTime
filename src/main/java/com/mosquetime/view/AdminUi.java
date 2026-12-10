package com.mosquetime.view;

import com.mosquetime.util.Style;

import javax.swing.*;
import java.awt.*;

/** Petits outils partagés par les écrans d'administration (même style partout). */
final class AdminUi {

    static final Color ERREUR = new Color(0xFF8A80);

    private AdminUi() {
    }

    static JLabel etiquette() {
        JLabel label = new JLabel();
        label.setFont(Style.PETIT);
        label.setForeground(Style.TEXTE);
        return label;
    }

    static JLabel titre() {
        JLabel label = new JLabel();
        label.setFont(Style.TITRE);
        label.setForeground(Style.OR);
        return label;
    }

    static JLabel statut() {
        JLabel label = new JLabel(" ");
        label.setFont(Style.PETIT);
        label.setForeground(Style.OR);
        return label;
    }

    static void styleListe(JList<?> liste) {
        liste.setFont(Style.PETIT);
        liste.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        liste.setBackground(Style.CARTE);
        liste.setForeground(Style.TEXTE);
        liste.setSelectionBackground(Style.OR);
        liste.setSelectionForeground(Style.FOND);
    }

    // Ajoute une ligne « étiquette + champ » dans un formulaire GridBagLayout
    static void ligne(JPanel formulaire, int numero, JLabel label, JComponent champ) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = numero;
        c.insets = new Insets(3, 5, 3, 10);
        c.anchor = GridBagConstraints.LINE_START;

        c.gridx = 0;
        formulaire.add(label, c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        formulaire.add(champ, c);
    }

    static JPanel ligneBoutons(JButton... boutons) {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 5));
        actions.setOpaque(false);
        for (JButton b : boutons) {
            actions.add(b);
        }
        return actions;
    }

    // Texte court pour la liste : on coupe les textes trop longs
    static String abrege(String texte, int max) {
        if (texte == null) {
            return "";
        }
        String une = texte.replace('\n', ' ').trim();
        return une.length() <= max ? une : une.substring(0, max) + "…";
    }

    static boolean confirmer(Component parent) {
        return JOptionPane.showConfirmDialog(parent, TextesAdmin.t("confirmer"),
                TextesAdmin.t("supprimer"), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
}
