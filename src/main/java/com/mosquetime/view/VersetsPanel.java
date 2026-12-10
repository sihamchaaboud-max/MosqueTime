package com.mosquetime.view;

import com.mosquetime.model.Theme;
import com.mosquetime.model.Verset;
import com.mosquetime.service.AdminService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Style;

import javax.swing.*;
import java.awt.*;

/** Administration des versets : liste, ajout, modification, suppression (avec choix du thème). */
public class VersetsPanel extends JPanel {

    private final AdminService service;
    private final Runnable surChangement;   // prévient l'écran principal (les versets affichés changent)

    private final DefaultListModel<Verset> modele = new DefaultListModel<>();
    private final JList<Verset> liste = new JList<>(modele);
    private final JComboBox<Theme> choixTheme = new JComboBox<>();
    private final JTextArea champTexte = new JTextArea(3, 40);
    private final JTextField champReference = new JTextField(25);

    private final JLabel titre = AdminUi.titre();
    private final JLabel etiquetteTheme = AdminUi.etiquette();
    private final JLabel etiquetteTexte = AdminUi.etiquette();
    private final JLabel etiquetteReference = AdminUi.etiquette();
    private final JLabel statut = AdminUi.statut();

    private final JButton boutonAjouter = new JButton();
    private final JButton boutonModifier = new JButton();
    private final JButton boutonSupprimer = new JButton();

    public VersetsPanel(AdminService service, Runnable surChangement) {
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
                Verset v = (Verset) valeur;
                setText(v.getReference() + "  —  " + AdminUi.abrege(v.getTexteArabe(), 60));
                return this;
            }
        });
        // Choisir un verset remplit le formulaire pour le modifier
        liste.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                remplirChamps(liste.getSelectedValue());
            }
        });

        choixTheme.setFont(Style.PETIT);
        choixTheme.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object valeur,
                    int index, boolean selectionne, boolean focus) {
                super.getListCellRendererComponent(l, valeur, index, selectionne, focus);
                setText(valeur == null ? "" : ((Theme) valeur).getNom());
                return this;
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
        AdminUi.ligne(formulaire, 0, etiquetteTheme, choixTheme);
        AdminUi.ligne(formulaire, 1, etiquetteTexte, new JScrollPane(champTexte));
        AdminUi.ligne(formulaire, 2, etiquetteReference, champReference);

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

    // Appelé par l'onglet Thèmes quand un thème est ajouté, renommé ou supprimé
    public void recharger() {
        Verset selection = liste.getSelectedValue();
        recharger(selection == null ? -1 : selection.getId());
    }

    private void ajouter() {
        try {
            service.ajouterVerset(idThemeChoisi(), champTexte.getText(), champReference.getText());
            recharger(-1);
            viderChamps();
            terminer("ok.ajoute");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    private void modifier() {
        Verset selection = liste.getSelectedValue();
        if (selection == null) {
            erreur("erreur.selection");
            return;
        }
        try {
            service.modifierVerset(selection.getId(), idThemeChoisi(),
                    champTexte.getText(), champReference.getText());
            recharger(selection.getId());
            terminer("ok.modifie");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    private void supprimer() {
        Verset selection = liste.getSelectedValue();
        if (selection == null) {
            erreur("erreur.selection");
            return;
        }
        if (!AdminUi.confirmer(this)) {
            return;
        }
        try {
            service.supprimerVerset(selection.getId());
            recharger(-1);
            viderChamps();
            terminer("ok.supprime");
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("erreur.ecriture");
        }
    }

    // Recharge la liste des thèmes et celle des versets ; idASelectionner = -1 : aucune sélection
    private void recharger(int idASelectionner) {
        Theme themeAvant = (Theme) choixTheme.getSelectedItem();
        choixTheme.removeAllItems();
        for (Theme t : service.getThemes()) {
            choixTheme.addItem(t);
        }
        if (themeAvant != null) {
            choisirTheme(themeAvant.getId());
        }

        modele.clear();
        modele.addAll(service.getVersets());
        for (int i = 0; i < modele.size(); i++) {
            if (modele.get(i).getId() == idASelectionner) {
                liste.setSelectedIndex(i);
                break;
            }
        }
    }

    private int idThemeChoisi() {
        Theme theme = (Theme) choixTheme.getSelectedItem();
        return (theme == null) ? -1 : theme.getId();
    }

    private void choisirTheme(int id) {
        for (int i = 0; i < choixTheme.getItemCount(); i++) {
            if (choixTheme.getItemAt(i).getId() == id) {
                choixTheme.setSelectedIndex(i);
                return;
            }
        }
    }

    private void remplirChamps(Verset v) {
        if (v == null) {
            return;
        }
        choisirTheme(v.getThemeId());
        champTexte.setText(v.getTexteArabe());
        champReference.setText(v.getReference());
    }

    private void viderChamps() {
        champTexte.setText("");
        champReference.setText("");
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

        // Le verset et sa référence sont en arabe : toujours de droite à gauche
        champTexte.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        champReference.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        titre.setText(TextesAdmin.t("titre.versets"));
        etiquetteTheme.setText(TextesAdmin.t("theme"));
        etiquetteTexte.setText(TextesAdmin.t("verset"));
        etiquetteReference.setText(TextesAdmin.t("reference"));
        boutonAjouter.setText(TextesAdmin.t("ajouter"));
        boutonModifier.setText(TextesAdmin.t("modifier"));
        boutonSupprimer.setText(TextesAdmin.t("supprimer"));
        statut.setText(" ");
        revalidate();
        repaint();
    }
}
