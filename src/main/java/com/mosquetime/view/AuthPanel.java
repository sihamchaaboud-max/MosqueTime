package com.mosquetime.view;

import java.awt.ComponentOrientation;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import com.mosquetime.service.AuthException;
import com.mosquetime.service.AuthService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Style;
import com.mosquetime.util.TextesUtilisateur;

/**
 * Connexion et inscription dans le même écran.
 *  - aucun compte n'existe encore : on commence par l'inscription (le premier compte est administrateur) ;
 *  - sinon on commence par la connexion, avec un lien « Créer un compte ».
 * Après une inscription réussie, la personne est connectée directement.
 */
public class AuthPanel extends JPanel {

    private final AuthService auth;
    private final Runnable fermer;

    private final JLabel titre = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel note = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel labelLogin = Dialogues.etiquette();
    private final JLabel labelMdp = Dialogues.etiquette();
    private final JLabel labelConfirmer = Dialogues.etiquette();
    private final JTextField login = Dialogues.champ();
    private final JPasswordField mdp = Dialogues.motDePasse();
    private final JPasswordField confirmation = Dialogues.motDePasse();
    private final BoutonArrondi principal = new BoutonArrondi(" ");
    private final JButton lien = new JButton(" ");
    private final JLabel message = new JLabel(" ", SwingConstants.CENTER);

    private boolean inscription;

    public AuthPanel(AuthService auth, Runnable fermer) {
        this.auth = auth;
        this.fermer = fermer;

        setLayout(new GridBagLayout());
        setOpaque(false);

        titre.setFont(Style.TITRE);
        titre.setForeground(Style.OR);
        note.setFont(Style.PETIT);
        note.setForeground(Style.OR);
        message.setFont(Style.PETIT);

        lien.setFont(Style.PETIT);
        lien.setForeground(Style.OR);
        lien.setContentAreaFilled(false);
        lien.setBorderPainted(false);
        lien.setFocusPainted(false);
        lien.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lien.addActionListener(e -> basculer(!inscription));

        principal.setPreferredSize(new Dimension(300, 46));
        principal.addActionListener(e -> {
            principal.setSelected(false);
            valider();
        });
        login.addActionListener(e -> valider());
        mdp.addActionListener(e -> valider());
        confirmation.addActionListener(e -> valider());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        int l = 0;
        c.gridy = l++; c.insets = new Insets(0, 0, 8, 0); add(titre, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 14, 0); add(note, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 4, 0); add(labelLogin, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 12, 0); add(login, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 4, 0); add(labelMdp, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 12, 0); add(mdp, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 4, 0); add(labelConfirmer, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 12, 0); add(confirmation, c);
        c.gridy = l++; c.insets = new Insets(4, 0, 8, 0); add(message, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 8, 0); c.fill = GridBagConstraints.NONE; add(principal, c);
        c.gridy = l;   c.insets = new Insets(0, 0, 0, 0); add(lien, c);

        basculer(auth.aucunCompte());
    }

    // true = inscription, false = connexion
    private void basculer(boolean versInscription) {
        // Sans compte, la connexion n'a pas de sens : on reste sur l'inscription
        this.inscription = versInscription || auth.aucunCompte();
        message.setText(" ");
        appliquerTextes();
    }

    private void valider() {
        String identifiant = login.getText();
        String motDePasse = new String(mdp.getPassword());
        String confirme = new String(confirmation.getPassword());

        try {
            if (inscription) {
                auth.inscrire(identifiant, motDePasse, confirme);
            }
            auth.connecter(identifiant, motDePasse);

            mdp.setText("");
            confirmation.setText("");
            if (fermer != null) {
                fermer.run();
            }
        } catch (AuthException e) {
            erreur(TextesUtilisateur.t(e.getCle(), e.getArguments()));
        } catch (RuntimeException e) {
            erreur(TextesUtilisateur.t("auth.erreur_ecriture"));
        }
        mdp.setText("");
        confirmation.setText("");
    }

    private void erreur(String texte) {
        message.setForeground(Dialogues.ERREUR);
        message.setText(texte);
    }

    private void appliquerTextes() {
        applyComponentOrientation(I18n.orientation());

        // Identifiant et mots de passe s'écrivent toujours de gauche à droite
        login.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        mdp.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        confirmation.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);

        titre.setText(TextesUtilisateur.t(inscription ? "auth.titre_inscription" : "auth.titre_connexion"));
        labelLogin.setText(TextesUtilisateur.t("auth.login"));
        labelMdp.setText(TextesUtilisateur.t("auth.mdp"));
        labelConfirmer.setText(TextesUtilisateur.t("auth.confirmer"));
        principal.setText(TextesUtilisateur.t(inscription ? "auth.bouton_inscription" : "auth.bouton_connexion"));
        lien.setText(TextesUtilisateur.t(inscription ? "auth.lien_connexion" : "auth.lien_inscription"));

        boolean premier = inscription && auth.aucunCompte();
        note.setText(premier ? TextesUtilisateur.t("auth.premier_compte") : " ");
        lien.setVisible(!auth.aucunCompte());

        labelConfirmer.setVisible(inscription);
        confirmation.setVisible(inscription);

        revalidate();
        repaint();
    }
}
