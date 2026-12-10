package com.mosquetime.view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;

import javax.swing.DefaultListModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

import com.mosquetime.service.SonService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.SonAdhan;
import com.mosquetime.util.Style;
import com.mosquetime.util.TextesUtilisateur;

/**
 * Gestion des sons d'adhan : réservée à l'administrateur.
 *  - ajouter un son (fichier WAV, vérifié avant d'être copié dans data/sons/) ;
 *  - supprimer un son ajouté (le son de l'application ne se supprime pas) ;
 *  - écouter un son ;
 *  - choisir l'adhan de la mosquée : c'est le son joué pour les visiteurs et pour les
 *    comptes qui n'ont pas choisi leur propre son.
 * Les comptes connectés choisissent ensuite leur son parmi cette liste (SonPanel).
 */
public class SonAdminPanel extends JPanel {

    private final SonService sons;
    private final SonAdhan apercu;

    private final JLabel titre = new JLabel(" ");
    private final JLabel aide = new JLabel(" ");
    private final JLabel mosquee = new JLabel(" ");
    private final JLabel statut = new JLabel(" ");

    private final DefaultListModel<String> modele = new DefaultListModel<>();
    private final JList<String> liste = new JList<>(modele);

    private final BoutonArrondi boutonAjouter = new BoutonArrondi(" ");
    private final BoutonArrondi boutonSupprimer = new BoutonArrondi(" ");
    private final BoutonArrondi boutonEcouter = new BoutonArrondi(" ");
    private final BoutonArrondi boutonArreter = new BoutonArrondi(" ");
    private final BoutonArrondi boutonMosquee = new BoutonArrondi(" ");

    public SonAdminPanel() {
        this(new SonService(), new SonAdhan());
    }

    public SonAdminPanel(SonService sons, SonAdhan apercu) {
        this.sons = sons;
        this.apercu = apercu;

        setLayout(new GridBagLayout());
        setOpaque(false);

        titre.setFont(Style.MOYEN);
        titre.setForeground(Style.OR);
        aide.setFont(Style.PETIT);
        aide.setForeground(Style.TEXTE);
        mosquee.setFont(Style.PETIT);
        mosquee.setForeground(Style.OR);
        statut.setFont(Style.PETIT);
        statut.setForeground(Style.OR);

        liste.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        liste.setFont(Style.PETIT);
        liste.setBackground(Dialogues.FOND_CHAMP);
        liste.setForeground(Style.TEXTE);
        liste.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object valeur,
                    int index, boolean selection, boolean focus) {
                super.getListCellRendererComponent(l, valeur, index, selection, focus);
                String nom = (String) valeur;
                boolean actif = nom.equals(SonAdminPanel.this.sons.sonDeLaMosquee());
                setText((actif ? "★  " : "     ") + nomAffiche(nom));
                setBorder(new EmptyBorder(6, 10, 6, 10));
                setBackground(selection ? Style.OR : Dialogues.FOND_CHAMP);
                setForeground(selection ? Color.BLACK : Style.TEXTE);
                return this;
            }
        });

        JScrollPane defilement = new JScrollPane(liste);
        defilement.setPreferredSize(new Dimension(420, 190));
        defilement.setBorder(null);

        boutonAjouter.setPreferredSize(new Dimension(170, 42));
        boutonSupprimer.setPreferredSize(new Dimension(130, 42));
        boutonEcouter.setPreferredSize(new Dimension(130, 42));
        boutonArreter.setPreferredSize(new Dimension(130, 42));
        boutonMosquee.setPreferredSize(new Dimension(290, 42));

        boutonAjouter.addActionListener(e -> {
            boutonAjouter.setSelected(false);
            ajouter();
        });
        boutonSupprimer.addActionListener(e -> {
            boutonSupprimer.setSelected(false);
            supprimer();
        });
        boutonEcouter.addActionListener(e -> {
            boutonEcouter.setSelected(false);
            String nom = liste.getSelectedValue();
            if (nom == null) {
                afficherStatut(TextesUtilisateur.t("son.aucun_choix"), true);
            } else {
                apercu.jouerApercu(nom);
            }
        });
        boutonArreter.addActionListener(e -> {
            boutonArreter.setSelected(false);
            apercu.arreter();
        });
        boutonMosquee.addActionListener(e -> {
            boutonMosquee.setSelected(false);
            definirSonDeLaMosquee();
        });

        JPanel ligne1 = ligne(boutonAjouter, boutonSupprimer);
        JPanel ligne2 = ligne(boutonEcouter, boutonArreter);
        JPanel ligne3 = ligne(boutonMosquee);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = 0; c.insets = new Insets(0, 0, 6, 0); add(titre, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 14, 0); add(aide, c);
        c.gridy = 2; c.insets = new Insets(0, 0, 14, 0); add(defilement, c);
        c.gridy = 3; c.insets = new Insets(0, 0, 10, 0); add(ligne1, c);
        c.gridy = 4; c.insets = new Insets(0, 0, 10, 0); add(ligne2, c);
        c.gridy = 5; c.insets = new Insets(0, 0, 10, 0); add(ligne3, c);
        c.gridy = 6; c.insets = new Insets(0, 0, 6, 0); add(mosquee, c);
        c.gridy = 7; c.insets = new Insets(0, 0, 0, 0); add(statut, c);

        chargerSons(null);
        appliquerTextes();
        I18n.ajouterEcouteur(this::appliquerTextes);
    }

    // ---------- Actions ----------

    private void ajouter() {
        if (!Session.estAdmin()) {
            return;
        }
        JFileChooser choix = new JFileChooser();
        choix.setDialogTitle(TextesUtilisateur.t("son.choisir_fichier"));
        choix.setAcceptAllFileFilterUsed(false);
        choix.setFileFilter(new FileNameExtensionFilter("WAV (*.wav)", "wav"));

        if (choix.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = choix.getSelectedFile();
        try {
            String nom = sons.ajouterSon(fichier);
            chargerSons(nom);
            afficherStatut(TextesUtilisateur.t("son.ajoute"), false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            afficherStatut(message(e), true);
        } catch (IOException e) {
            System.err.println("Son non ajouté : " + e.getMessage());
            afficherStatut(TextesUtilisateur.t("son.erreur_ecriture"), true);
        }
    }

    private void supprimer() {
        String nom = liste.getSelectedValue();
        if (nom == null) {
            afficherStatut(TextesUtilisateur.t("son.aucun_choix"), true);
            return;
        }
        apercu.arreter();
        try {
            sons.supprimerSon(nom);
            chargerSons(null);
            afficherStatut(TextesUtilisateur.t("son.supprime"), false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            afficherStatut(message(e), true);
        } catch (IOException e) {
            System.err.println("Son non supprimé : " + e.getMessage());
            afficherStatut(TextesUtilisateur.t("son.erreur_ecriture"), true);
        }
    }

    private void definirSonDeLaMosquee() {
        String nom = liste.getSelectedValue();
        if (nom == null) {
            afficherStatut(TextesUtilisateur.t("son.aucun_choix"), true);
            return;
        }
        try {
            sons.definirSonDeLaMosquee(nom);
            chargerSons(nom);
            afficherStatut(TextesUtilisateur.t("son.mosquee_ok"), false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            afficherStatut(message(e), true);
        } catch (IOException e) {
            System.err.println("Son de la mosquée non enregistré : " + e.getMessage());
            afficherStatut(TextesUtilisateur.t("son.erreur_ecriture"), true);
        }
    }

    // ---------- Affichage ----------

    // Recharge la liste ; « aSelectionner » (peut être null) est sélectionné s'il existe
    private void chargerSons(String aSelectionner) {
        modele.clear();
        for (String nom : sons.sonsDisponibles()) {
            modele.addElement(nom);
        }
        if (aSelectionner != null && modele.contains(aSelectionner)) {
            liste.setSelectedValue(aSelectionner, true);
        }
        majMosquee();
        liste.repaint();
    }

    private void majMosquee() {
        mosquee.setText(TextesUtilisateur.t("son.mosquee_actuel", nomAffiche(sons.sonDeLaMosquee())));
    }

    private void afficherStatut(String texte, boolean erreur) {
        statut.setText(texte);
        statut.setForeground(erreur ? Dialogues.ERREUR : Style.OR);
    }

    // Les messages des exceptions du service sont des clés de traduction
    private static String message(RuntimeException e) {
        String cle = e.getMessage();
        return (cle == null) ? TextesUtilisateur.t("son.erreur_ecriture") : TextesUtilisateur.t(cle);
    }

    private void appliquerTextes() {
        applyComponentOrientation(I18n.orientation());
        titre.setText(TextesUtilisateur.t("son.admin_titre"));
        aide.setText(TextesUtilisateur.t("son.admin_aide"));
        boutonAjouter.setText(TextesUtilisateur.t("son.ajouter"));
        boutonSupprimer.setText(TextesUtilisateur.t("son.supprimer"));
        boutonEcouter.setText(TextesUtilisateur.t("son.ecouter"));
        boutonArreter.setText(TextesUtilisateur.t("son.arreter"));
        boutonMosquee.setText(TextesUtilisateur.t("son.mosquee_definir"));
        majMosquee();
        statut.setText(" ");
        liste.repaint();
        revalidate();
        repaint();
    }

    private static String nomAffiche(String nom) {
        if (nom == null) {
            return "";
        }
        if (SonService.SON_PAR_DEFAUT.equals(nom)) {
            return TextesUtilisateur.t("son.defaut");
        }
        return nom.toLowerCase().endsWith(".wav") ? nom.substring(0, nom.length() - 4) : nom;
    }

    private static JPanel ligne(BoutonArrondi... boutons) {
        JPanel ligne = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        ligne.setOpaque(false);
        for (BoutonArrondi b : boutons) {
            ligne.add(b);
        }
        return ligne;
    }

    @Override
    public void removeNotify() {
        apercu.arreter();
        super.removeNotify();
    }
}
