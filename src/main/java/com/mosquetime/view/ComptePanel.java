package com.mosquetime.view;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingConstants;

import com.mosquetime.service.AuthException;
import com.mosquetime.service.AuthService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.Style;
import com.mosquetime.util.TextesUtilisateur;

/** « Mon compte » : identifiant, rôle, changement du mot de passe et déconnexion. */
public class ComptePanel extends JPanel {

    private final AuthService auth;
    private final Runnable fermer;

    private final JLabel statut = new JLabel(" ", SwingConstants.CENTER);
    private final JPasswordField ancien = Dialogues.motDePasse();
    private final JPasswordField nouveau = Dialogues.motDePasse();
    private final JPasswordField confirmation = Dialogues.motDePasse();

    public ComptePanel(AuthService auth, Runnable fermer) {
        this.auth = auth;
        this.fermer = fermer;

        setLayout(new GridBagLayout());
        setOpaque(false);

        JLabel titre = new JLabel(TextesUtilisateur.t("compte.titre"), SwingConstants.CENTER);
        titre.setFont(Style.TITRE);
        titre.setForeground(Style.OR);

        String role = Session.getRole().name();
        JLabel identifiant = Dialogues.etiquette();
        identifiant.setText(TextesUtilisateur.t("compte.identifiant", Session.getNom()));
        JLabel roleLabel = Dialogues.etiquette();
        roleLabel.setText(TextesUtilisateur.t("compte.role", TextesUtilisateur.t("compte.role_" + role)));

        JLabel sousTitre = new JLabel(TextesUtilisateur.t("compte.changer_mdp"));
        sousTitre.setFont(Style.MOYEN);
        sousTitre.setForeground(Style.OR);

        statut.setFont(Style.PETIT);

        BoutonArrondi valider = new BoutonArrondi(TextesUtilisateur.t("compte.valider"));
        valider.setPreferredSize(new Dimension(200, 44));
        valider.addActionListener(e -> {
            valider.setSelected(false);
            changerMotDePasse();
        });

        BoutonArrondi deconnexion = new BoutonArrondi(TextesUtilisateur.t("menu.deconnexion"));
        deconnexion.setPreferredSize(new Dimension(260, 44));
        deconnexion.addActionListener(e -> {
            deconnexion.setSelected(false);
            auth.deconnecter();
            if (fermer != null) {
                fermer.run();
            }
        });

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        int l = 0;
        c.gridy = l++; c.insets = new Insets(0, 0, 14, 0); add(titre, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 4, 0); add(identifiant, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 22, 0); add(roleLabel, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 10, 0); add(sousTitre, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 4, 0); add(etiquette("compte.ancien"), c);
        c.gridy = l++; c.insets = new Insets(0, 0, 10, 0); add(ancien, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 4, 0); add(etiquette("compte.nouveau"), c);
        c.gridy = l++; c.insets = new Insets(0, 0, 10, 0); add(nouveau, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 4, 0); add(etiquette("compte.confirmer"), c);
        c.gridy = l++; c.insets = new Insets(0, 0, 10, 0); add(confirmation, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 8, 0); add(statut, c);
        c.gridy = l++; c.insets = new Insets(0, 0, 18, 0); c.fill = GridBagConstraints.NONE; add(valider, c);
        c.gridy = l;   c.insets = new Insets(0, 0, 0, 0); add(deconnexion, c);

        applyComponentOrientation(I18n.orientation());
        ancien.setComponentOrientation(java.awt.ComponentOrientation.LEFT_TO_RIGHT);
        nouveau.setComponentOrientation(java.awt.ComponentOrientation.LEFT_TO_RIGHT);
        confirmation.setComponentOrientation(java.awt.ComponentOrientation.LEFT_TO_RIGHT);
    }

    private JLabel etiquette(String cle) {
        JLabel label = Dialogues.etiquette();
        label.setText(TextesUtilisateur.t(cle));
        return label;
    }

    private void changerMotDePasse() {
        try {
            auth.changerMotDePasse(new String(ancien.getPassword()),
                    new String(nouveau.getPassword()), new String(confirmation.getPassword()));
            statut.setForeground(Style.OR);
            statut.setText(TextesUtilisateur.t("compte.enregistre"));
        } catch (AuthException e) {
            statut.setForeground(Dialogues.ERREUR);
            statut.setText(TextesUtilisateur.t(e.getCle(), e.getArguments()));
        } catch (RuntimeException e) {
            statut.setForeground(Dialogues.ERREUR);
            statut.setText(TextesUtilisateur.t("auth.erreur_ecriture"));
        }
        ancien.setText("");
        nouveau.setText("");
        confirmation.setText("");
    }
}
