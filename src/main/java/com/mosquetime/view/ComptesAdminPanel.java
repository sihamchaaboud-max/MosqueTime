package com.mosquetime.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

import com.mosquetime.model.Role;
import com.mosquetime.model.Utilisateur;
import com.mosquetime.service.AuthException;
import com.mosquetime.service.AuthService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.Style;
import com.mosquetime.util.TextesUtilisateur;

/**
 * Gestion des comptes, réservée à l'administrateur : changer le rôle d'un autre compte,
 * l'activer ou le désactiver. Le service refuse de modifier son propre compte.
 */
public class ComptesAdminPanel extends JPanel {

    private final AuthService auth;

    private final DefaultListModel<Utilisateur> modele = new DefaultListModel<>();
    private final JList<Utilisateur> liste = new JList<>(modele);
    private final BoutonArrondi boutonRole = new BoutonArrondi(" ");
    private final BoutonArrondi boutonActif = new BoutonArrondi(" ");
    private final JLabel statut = new JLabel(" ", SwingConstants.CENTER);

    public ComptesAdminPanel(AuthService auth) {
        this.auth = auth;

        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JLabel titre = new JLabel(TextesUtilisateur.t("comptes.titre"), SwingConstants.CENTER);
        titre.setFont(Style.MOYEN);
        titre.setForeground(Style.OR);

        liste.setFont(Style.PETIT);
        liste.setBackground(Dialogues.FOND_CHAMP);
        liste.setForeground(Style.TEXTE);
        liste.setSelectionBackground(Style.OR);
        liste.setSelectionForeground(Style.FOND);
        liste.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        liste.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object valeur,
                    int index, boolean selection, boolean focus) {
                super.getListCellRendererComponent(l, valeur, index, selection, focus);
                Utilisateur u = (Utilisateur) valeur;
                setText(u.getLogin() + "  -  " + TextesUtilisateur.t("compte.role_" + u.getRole().name())
                        + "  -  " + TextesUtilisateur.t(u.isActif() ? "comptes.actif" : "comptes.inactif"));
                setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                return this;
            }
        });
        liste.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                majBoutons();
            }
        });

        JScrollPane defilement = new JScrollPane(liste);
        defilement.setPreferredSize(new Dimension(520, 230));
        defilement.setBorder(BorderFactory.createLineBorder(new java.awt.Color(255, 255, 255, 60)));

        boutonRole.addActionListener(e -> {
            boutonRole.setSelected(false);
            changerRole();
        });
        boutonActif.addActionListener(e -> {
            boutonActif.setSelected(false);
            changerActif();
        });
        boutonRole.setPreferredSize(new Dimension(250, 44));
        boutonActif.setPreferredSize(new Dimension(200, 44));

        statut.setFont(Style.PETIT);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        boutons.setOpaque(false);
        boutons.add(boutonRole);
        boutons.add(boutonActif);

        JPanel bas = new JPanel(new GridLayout(2, 1, 0, 8));
        bas.setOpaque(false);
        bas.add(boutons);
        bas.add(statut);

        add(titre, BorderLayout.NORTH);
        add(defilement, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);

        recharger(null);
        applyComponentOrientation(I18n.orientation());
    }

    private void recharger(String loginSelectionne) {
        modele.clear();
        try {
            auth.lister().forEach(modele::addElement);
        } catch (AuthException e) {
            erreur(e);
        }
        if (loginSelectionne != null) {
            for (int i = 0; i < modele.size(); i++) {
                if (modele.get(i).getLogin().equalsIgnoreCase(loginSelectionne)) {
                    liste.setSelectedIndex(i);
                    break;
                }
            }
        }
        majBoutons();
    }

    // Les boutons s'adaptent au compte choisi ; ils sont inactifs pour son propre compte
    private void majBoutons() {
        Utilisateur u = liste.getSelectedValue();
        boolean autre = u != null && !u.getLogin().equalsIgnoreCase(Session.getNom());
        boutonRole.setEnabled(autre);
        boutonActif.setEnabled(autre);
        boutonRole.setText(TextesUtilisateur.t(u != null && u.getRole() == Role.ADMIN
                ? "comptes.passer_utilisateur" : "comptes.passer_admin"));
        boutonActif.setText(TextesUtilisateur.t(u != null && !u.isActif()
                ? "comptes.activer" : "comptes.desactiver"));
    }

    private void changerRole() {
        Utilisateur u = liste.getSelectedValue();
        if (u == null) {
            return;
        }
        try {
            auth.changerRole(u.getLogin(), u.getRole() == Role.ADMIN ? Role.UTILISATEUR : Role.ADMIN);
            statut.setText(" ");
        } catch (AuthException e) {
            erreur(e);
        }
        recharger(u.getLogin());
    }

    private void changerActif() {
        Utilisateur u = liste.getSelectedValue();
        if (u == null) {
            return;
        }
        try {
            auth.changerActif(u.getLogin(), !u.isActif());
            statut.setText(" ");
        } catch (AuthException e) {
            erreur(e);
        }
        recharger(u.getLogin());
    }

    private void erreur(AuthException e) {
        statut.setForeground(Dialogues.ERREUR);
        statut.setText(TextesUtilisateur.t(e.getCle(), e.getArguments()));
    }
}
