package com.mosquetime.view;

import com.mosquetime.model.Annonce;
import com.mosquetime.service.AdminService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Style;

import javax.swing.*;
import java.awt.*;

/** Administration des annonces : liste, ajout, modification, suppression. */
public class AnnoncesPanel extends JPanel {

    private final AdminService service;

    private final DefaultListModel<Annonce> modele = new DefaultListModel<>();
    private final JList<Annonce> liste = new JList<>(modele);
    private final JTextArea champTexte = new JTextArea(4, 40);

    private final JLabel titre = AdminUi.titre();
    private final JLabel etiquetteTexte = AdminUi.etiquette();
    private final JLabel statut = AdminUi.statut();

    private final JButton boutonAjouter = new JButton();
    private final JButton boutonModifier = new JButton();
    private final JButton boutonSupprimer = new JButton();

    public AnnoncesPanel(AdminService service) {
        this.service = service;

        setLayout(new BorderLayout(0, 15));
        setBackground(Style.FOND);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        AdminUi.styleListe(liste);
        liste.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object valeur,
                    int index, boolean selectionne, boolean focus) {
                super.getListCellRendererComponent(l, valeur, index, selectionne, focus);
                setText(AdminUi.abrege(((Annonce) valeur).getTexte(), 90));
                return this;
            }
        });
        liste.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && liste.getSelectedValue() != null) {
                champTexte.setText(liste.getSelectedValue().getTexte());
            }
        });

        champTexte.setLineWrap(true);
        champTexte.setWrapStyleWord(true);
        champTexte.setFont(Style.PETIT);

        boutonAjouter.addActionListener(e -> ajouter());
        boutonModifier.addActionListener(e -> modifier());
        boutonSupprimer.addActionListener(e -> supprimer());

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        AdminUi.ligne(formulaire, 0, etiquetteTexte, new JScrollPane(champTexte));

        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(formulaire, BorderLayout.NORTH);
        bas.add(AdminUi.ligneBoutons(boutonAjouter, boutonModifier, boutonSupprimer), BorderLayout.CENTER);
        bas.add(statut, BorderLayout.SOUTH);

        add(titre, BorderLayout.NORTH);
        add(new JScrollPane(liste), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);

        recharger(-1);
        appliquerLangue();
        I18n.ajouterEcouteur(this::appliquerLangue);
    }

    private void ajouter() {
        try {
            service.ajouterAnnonce(champTexte.getText());
            recharger(-1);
            champTexte.setText("");
            ok("ok.ajoute");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    private void modifier() {
        Annonce selection = liste.getSelectedValue();
        if (selection == null) {
            erreur("erreur.selection");
            return;
        }
        try {
            service.modifierAnnonce(selection.getId(), champTexte.getText());
            recharger(selection.getId());
            ok("ok.modifie");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    private void supprimer() {
        Annonce selection = liste.getSelectedValue();
        if (selection == null) {
            erreur("erreur.selection");
            return;
        }
        if (!AdminUi.confirmer(this)) {
            return;
        }
        try {
            service.supprimerAnnonce(selection.getId());
            recharger(-1);
            champTexte.setText("");
            ok("ok.supprime");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    private void recharger(int idASelectionner) {
        modele.clear();
        modele.addAll(service.getAnnonces());
        for (int i = 0; i < modele.size(); i++) {
            if (modele.get(i).getId() == idASelectionner) {
                liste.setSelectedIndex(i);
                break;
            }
        }
    }

    private void ok(String cleMessage) {
        statut.setForeground(Style.OR);
        statut.setText(TextesAdmin.t(cleMessage));
    }

    private void erreur(String cleMessage) {
        statut.setForeground(AdminUi.ERREUR);
        statut.setText(TextesAdmin.t(cleMessage));
    }

    private void appliquerLangue() {
        applyComponentOrientation(I18n.orientation());
        titre.setText(TextesAdmin.t("titre.annonces"));
        etiquetteTexte.setText(TextesAdmin.t("annonce"));
        boutonAjouter.setText(TextesAdmin.t("ajouter"));
        boutonModifier.setText(TextesAdmin.t("modifier"));
        boutonSupprimer.setText(TextesAdmin.t("supprimer"));
        statut.setText(" ");
        revalidate();
        repaint();
    }
}
