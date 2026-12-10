package com.mosquetime.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.Window;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import com.mosquetime.util.I18n;
import com.mosquetime.util.Style;

/** Fenêtres et champs communs aux écrans de l'utilisateur (même style sombre que l'application). */
final class Dialogues {

    static final Color FOND_CHAMP = new Color(0x1F2D45);
    static final Color ERREUR = new Color(0xFF6B5B);

    private Dialogues() {
    }

    /**
     * Ouvre une fenêtre modale au style de l'application. La fabrique reçoit l'action qui
     * ferme la fenêtre (pour un bouton « Fermer » ou « Se déconnecter »).
     */
    static JDialog ouvrir(Component parent, String titre, Function<Runnable, JComponent> fabrique) {
        Window fenetre = (parent == null) ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog boite = new JDialog(fenetre, titre, Dialog.ModalityType.APPLICATION_MODAL);

        JComponent contenu = fabrique.apply(boite::dispose);

        JPanel cadre = new JPanel(new BorderLayout());
        cadre.setBackground(Style.FOND);
        cadre.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        cadre.add(contenu, BorderLayout.CENTER);

        JScrollPane defilement = new JScrollPane(cadre);
        defilement.setBorder(null);
        defilement.getViewport().setBackground(Style.FOND);
        defilement.getVerticalScrollBar().setUnitIncrement(16);

        boite.setContentPane(defilement);
        boite.applyComponentOrientation(I18n.orientation());
        boite.pack();

        // Jamais plus grande que l'écran, avec la place pour la barre de défilement
        Dimension ecran = Toolkit.getDefaultToolkit().getScreenSize();
        boite.setSize(Math.min(Math.max(boite.getWidth() + 24, 480), (int) (ecran.width * 0.9)),
                Math.min(boite.getHeight() + 24, (int) (ecran.height * 0.85)));
        boite.setLocationRelativeTo(parent);
        boite.setVisible(true);
        return boite;
    }

    static JTextField champ() {
        JTextField champ = new JTextField(20);
        style(champ);
        return champ;
    }

    static JPasswordField motDePasse() {
        JPasswordField champ = new JPasswordField(20);
        style(champ);
        return champ;
    }

    private static void style(JTextField champ) {
        champ.setFont(Style.PETIT);
        champ.setBackground(FOND_CHAMP);
        champ.setForeground(Style.TEXTE);
        champ.setCaretColor(Style.OR);
        champ.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 70)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
    }

    static JLabel etiquette() {
        JLabel label = new JLabel(" ");
        label.setFont(Style.PETIT);
        label.setForeground(Style.TEXTE);
        return label;
    }
}
