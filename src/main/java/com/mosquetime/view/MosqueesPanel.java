package com.mosquetime.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.ComponentOrientation;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

import com.mosquetime.model.Mosquee;
import com.mosquetime.service.MosqueeService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.Style;
import com.mosquetime.util.TextesUtilisateur;

/**
 * Les mosquées enregistrées, avec leur nom dans la langue choisie (● = affichée à l'écran).
 * Tout compte connecté peut les consulter et modifier leurs noms (français, arabe, anglais),
 * comme dans l'administration ; seul l'administrateur peut choisir celle qui s'affiche
 * sur l'écran.
 */
public class MosqueesPanel extends JPanel {

    private final MosqueeService service;
    private final Runnable apresChoix;

    private final DefaultListModel<Mosquee> modele = new DefaultListModel<>();
    private final JList<Mosquee> liste = new JList<>(modele);
    private final JLabel titre = new JLabel(" ", SwingConstants.CENTER);
    private final BoutonArrondi boutonAfficher = new BoutonArrondi(" ");

    // Formulaire des noms : le nom français identifie la mosquée (lecture seule)
    private final JLabel etiquetteNomFr = Dialogues.etiquette();
    private final JLabel etiquetteNomAr = Dialogues.etiquette();
    private final JLabel etiquetteNomEn = Dialogues.etiquette();
    private final JTextField champNomFr = Dialogues.champ();
    private final JTextField champNomAr = Dialogues.champ();
    private final JTextField champNomEn = Dialogues.champ();
    private final BoutonArrondi boutonEnregistrer = new BoutonArrondi(" ");
    private final JLabel statut = new JLabel(" ", SwingConstants.CENTER);

    // apresChoix : appelé quand l'administrateur change la mosquée affichée (rafraîchit l'écran)
    public MosqueesPanel(MosqueeService service, Runnable apresChoix) {
        this.service = service;
        this.apresChoix = apresChoix;

        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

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
                Mosquee m = (Mosquee) valeur;
                String ville = (m.getVille() == null || m.getVille().isBlank()) ? "" : "  -  " + m.getVille();
                setText((m.isActive() ? "\u25CF " : "    ") + m.getNom(I18n.getLangue()) + ville);
                setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
                return this;
            }
        });

        JScrollPane defilement = new JScrollPane(liste);
        defilement.setPreferredSize(new Dimension(460, 220));
        defilement.setBorder(BorderFactory.createLineBorder(new java.awt.Color(255, 255, 255, 60)));

        boutonAfficher.setPreferredSize(new Dimension(300, 44));
        boutonAfficher.addActionListener(e -> {
            boutonAfficher.setSelected(false);
            afficherSelection();
        });
        boutonAfficher.setVisible(Session.estAdmin());

        // Choisir une mosquée remplit le formulaire avec ses noms
        liste.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                remplirChamps(liste.getSelectedValue());
            }
        });

        champNomFr.setEditable(false);
        champNomFr.setFocusable(false);
        statut.setFont(Style.PETIT);
        statut.setForeground(Style.OR);

        boutonEnregistrer.setPreferredSize(new Dimension(300, 44));
        boutonEnregistrer.addActionListener(e -> {
            boutonEnregistrer.setSelected(false);
            enregistrerNoms();
        });

        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        ligne(formulaire, 0, etiquetteNomFr, champNomFr);
        ligne(formulaire, 1, etiquetteNomAr, champNomAr);
        ligne(formulaire, 2, etiquetteNomEn, champNomEn);

        // Boutons l'un sous l'autre : la fenêtre garde la même largeur
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        boutonEnregistrer.setAlignmentX(Component.CENTER_ALIGNMENT);
        boutonAfficher.setAlignmentX(Component.CENTER_ALIGNMENT);
        actions.add(boutonEnregistrer);
        actions.add(Box.createVerticalStrut(8));
        actions.add(boutonAfficher);

        JPanel bas = new JPanel(new BorderLayout(0, 6));
        bas.setOpaque(false);
        bas.add(formulaire, BorderLayout.NORTH);
        bas.add(actions, BorderLayout.CENTER);
        bas.add(statut, BorderLayout.SOUTH);

        add(titre, BorderLayout.NORTH);
        add(defilement, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);

        recharger();
        applyComponentOrientation(I18n.orientation());
        titre.setText(TextesUtilisateur.t("mosquees.titre"));
        boutonAfficher.setText(TextesUtilisateur.t("mosquees.afficher"));

        etiquetteNomFr.setText(I18n.t("mosquees.nom_fr"));
        etiquetteNomAr.setText(I18n.t("mosquees.nom_ar"));
        etiquetteNomEn.setText(I18n.t("mosquees.nom_en"));
        boutonEnregistrer.setText(I18n.t("mosquees.traduire"));

        // Les noms latins se lisent de gauche à droite, le nom arabe de droite à gauche
        champNomFr.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        champNomEn.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        champNomAr.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
    }

    public int nombreDeMosquees() {
        return modele.getSize();
    }

    // Recharge la liste en gardant la sélection
    private void recharger() {
        Mosquee avant = liste.getSelectedValue();
        String nomSelection = (avant == null) ? null : avant.getNom();

        modele.clear();
        service.getMosquees().forEach(modele::addElement);

        if (nomSelection != null) {
            for (int i = 0; i < modele.size(); i++) {
                if (nomSelection.equals(modele.get(i).getNom())) {
                    liste.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void remplirChamps(Mosquee m) {
        if (m == null) {
            return;
        }
        champNomFr.setText(texte(m.getNom()));
        champNomAr.setText(texte(m.getNomAr()));
        champNomEn.setText(texte(m.getNomEn()));
        statut.setText(" ");
    }

    // Enregistre les noms arabe et anglais de la mosquée sélectionnée (comme dans l'administration)
    private void enregistrerNoms() {
        Mosquee selection = liste.getSelectedValue();
        if (selection == null) {
            erreur("mosquees.erreur_selection");
            return;
        }
        if (!Session.estConnecte()) {
            return;
        }
        try {
            service.traduire(selection.getNom(), champNomAr.getText(), champNomEn.getText());
            recharger();
            if (apresChoix != null) {
                apresChoix.run();   // l'écran principal relit le nom
            }
            statut.setText(I18n.t("mosquees.enregistre"));
        } catch (IllegalArgumentException e) {
            erreur(e.getMessage());
        } catch (RuntimeException e) {
            erreur("mosquees.erreur_ecriture");
        }
    }

    private void ligne(JPanel formulaire, int numero, JLabel label, JTextField champ) {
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

    // Le message d'une exception est une clé de traduction
    private void erreur(String cle) {
        JOptionPane.showMessageDialog(this, I18n.t(cle), I18n.t("mosquees.titre"),
                JOptionPane.WARNING_MESSAGE);
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }

    // Réservé à l'administrateur : le service refuse tout autre rôle
    private void afficherSelection() {
        Mosquee choisie = liste.getSelectedValue();
        if (choisie == null || !Session.estAdmin()) {
            return;
        }
        service.choisir(choisie.getNom());
        recharger();
        if (apresChoix != null) {
            apresChoix.run();
        }
    }
}
