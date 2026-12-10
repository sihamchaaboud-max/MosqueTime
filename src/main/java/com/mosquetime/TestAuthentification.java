package com.mosquetime;

import java.awt.BorderLayout;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;

import com.mosquetime.controller.EcranController;
import com.mosquetime.service.MosqueeService;
import com.mosquetime.view.BarreUtilisateur;
import com.mosquetime.view.NormalPanel;

/**
 * Banc d'essai de la connexion et du menu, sans lancer toute l'application :
 * l'écran principal avec les icônes de compte et de menu.
 *
 * Lancer : mvn compile exec:java "-Dexec.mainClass=com.mosquetime.TestAuthentification"
 *
 * À essayer : l'icône de personnage en haut à gauche (inscription la première fois : le premier
 * compte est administrateur), puis l'icône de menu qui apparaît une fois connecté.
 * Les comptes sont enregistrés dans data/utilisateurs.json (supprimer ce fichier pour repartir de zéro).
 */
public class TestAuthentification {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {

            EcranController controller = new EcranController();
            MosqueeService mosquees = new MosqueeService();
            NormalPanel normal = new NormalPanel(controller, mosquees);

            JPanel contenu = new JPanel(new BorderLayout());
            contenu.add(normal, BorderLayout.CENTER);

            JFrame fenetre = new JFrame("MosqueTime - Test de la connexion");
            fenetre.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            fenetre.setContentPane(contenu);
            fenetre.setSize(1280, 760);
            fenetre.setLocationRelativeTo(null);

            // Même ligne que dans Main, juste avant setVisible(true)
            BarreUtilisateur.installer(fenetre, normal, mosquees,
                    normal::actualiserNomMosquee, normal::actualiserFond);

            fenetre.setVisible(true);

            new Timer(1000, e -> normal.rafraichir()).start();
        });
    }
}
