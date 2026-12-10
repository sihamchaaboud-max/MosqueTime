package com.mosquetime.view;

import com.mosquetime.model.Theme;
import com.mosquetime.service.AdminService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Style;

import javax.swing.*;
import java.awt.*;

/** Administration des thèmes : liste, ajout, modification, suppression. */
public class ThemesPanel extends JPanel {

    private final AdminService service;
    private final Runnable surChangement;   // prévient l'onglet Versets (la liste des thèmes a changé)

    private final DefaultListModel<Theme> modele = new DefaultListModel<>();
    private final JList<Theme> liste = new JList<>(modele);
    private final JTextField champNom = new JTextField(25);

    private final JLabel titre = AdminUi.titre();
    private final JLabel etiquetteNom = AdminUi.etiquette();
    private final JLabel statut = AdminUi.statut();

    private final JButton boutonAjouter = new JButton();
    private final JButton boutonModifier = new JButton();
    private final JButton boutonSupprimer = new JButton();

    public ThemesPanel(AdminService service, Runnable surChangement) {
        this.service = service;
        this.surChangement = surChangement;

        setLayout(new BorderLayout(0, 15));
        setBackground(Style.FOND);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        AdminUi.styleListe(liste);
        liste.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object valeur,
                    int index, boolean selectionne, boolean focus) {
                super.getListCellRendererComponent(l, valeur, index, selectionne, focus);
                setText(((Theme) valeur).getNom());
                return this;
            }
        });
        // Choisir un thème dans la liste remplit le champ pour le modifier
        liste.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && liste.getSelectedValue() != null) {
                champNom.setText(liste.getSelectedValue().getNom());
            }
        });

        boutonAjouter.addActionListener(e -> ajouter());
        boutonModifier.addActionListener(e -> modifier());
        boutonSupprimer.addActionListener(e -> supprimer());

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        AdminUi.ligne(formulaire, 0, etiquetteNom, champNom);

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
            service.ajouterTheme(champNom.getText());
            recharger(-1);
            champNom.setText("");
            terminer("ok.ajoute");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    private void modifier() {
        Theme selection = liste.getSelectedValue();
        if (selection == null) {
            erreur("erreur.selection");
            return;
        }
        try {
            service.modifierTheme(selection.getId(), champNom.getText());
            recharger(selection.getId());
            terminer("ok.modifie");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    private void supprimer() {
        Theme selection = liste.getSelectedValue();
        if (selection == null) {
            erreur("erreur.selection");
            return;
        }
        if (!AdminUi.confirmer(this)) {
            return;
        }
        try {
            service.supprimerTheme(selection.getId());
            recharger(-1);
            champNom.setText("");
            terminer("ok.supprime");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    // Recharge la liste ; idASelectionner = -1 pour ne rien sélectionner
    private void recharger(int idASelectionner) {
        modele.clear();
        modele.addAll(service.getThemes());
        for (int i = 0; i < modele.size(); i++) {
            if (modele.get(i).getId() == idASelectionner) {
                liste.setSelectedIndex(i);
                break;
            }
        }
    }

    private void terminer(String cleMessage) {
        statut.setForeground(Style.OR);
        statut.setText(TextesAdmin.t(cleMessage));
        surChangement.run();
    }

    private void erreur(String cleMessage) {
        statut.setForeground(AdminUi.ERREUR);
        statut.setText(TextesAdmin.t(cleMessage));
    }

    private void appliquerLangue() {
        applyComponentOrientation(I18n.orientation());
        titre.setText(TextesAdmin.t("titre.themes"));
        etiquetteNom.setText(TextesAdmin.t("nom"));
        boutonAjouter.setText(TextesAdmin.t("ajouter"));
        boutonModifier.setText(TextesAdmin.t("modifier"));
        boutonSupprimer.setText(TextesAdmin.t("supprimer"));
        statut.setText(" ");
        revalidate();
        repaint();
    }
}
