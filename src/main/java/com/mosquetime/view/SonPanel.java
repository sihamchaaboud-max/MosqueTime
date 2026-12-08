package com.mosquetime.view;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;

import com.mosquetime.service.PreferencesService;
import com.mosquetime.service.SonService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.SonAdhan;
import com.mosquetime.util.Style;
import com.mosquetime.util.TextesUtilisateur;

/**
 * Choix du son de l'adhan pour le compte connecté, avec écoute.
 * Le choix est enregistré dans le compte (preferences.json) et joué à la place du son par défaut
 * tant que ce compte est connecté.
 */
public class SonPanel extends JPanel {

    private final SonService sons;
    private final PreferencesService preferences;
    private final SonAdhan apercu;

    private final JLabel titre = new JLabel(" ");
    private final JComboBox<String> choixSon = new JComboBox<>();
    private final BoutonArrondi boutonEcouter = new BoutonArrondi(" ");
    private final BoutonArrondi boutonArreter = new BoutonArrondi(" ");
    private final JLabel statut = new JLabel(" ");

    private boolean enChargement = false;

    public SonPanel() {
        this(new SonService(), PreferencesService.partage(), new SonAdhan());
    }

    public SonPanel(SonService sons, PreferencesService preferences, SonAdhan apercu) {
        this.sons = sons;
        this.preferences = preferences;
        this.apercu = apercu;

        setLayout(new GridBagLayout());
        setOpaque(false);

        titre.setFont(Style.MOYEN);
        titre.setForeground(Style.OR);
        statut.setFont(Style.PETIT);
        statut.setForeground(Style.OR);

        choixSon.setFont(Style.PETIT);
        choixSon.setBackground(Dialogues.FOND_CHAMP);
        choixSon.setForeground(Style.TEXTE);
        choixSon.setPreferredSize(new Dimension(300, 40));
        choixSon.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> liste, Object valeur,
                    int index, boolean selection, boolean focus) {
                super.getListCellRendererComponent(liste, valeur, index, selection, focus);
                setText(nomAffiche((String) valeur));
                setBackground(selection ? Style.OR : Dialogues.FOND_CHAMP);
                setForeground(selection ? Color.BLACK : Style.TEXTE);
                return this;
            }
        });
        choixSon.addActionListener(e -> {
            if (!enChargement) {
                sonChoisi();
            }
        });

        boutonEcouter.setPreferredSize(new Dimension(140, 42));
        boutonArreter.setPreferredSize(new Dimension(140, 42));
        boutonEcouter.addActionListener(e -> {
            boutonEcouter.setSelected(false);
            String nom = (String) choixSon.getSelectedItem();
            if (nom != null) {
                apercu.jouerApercu(nom);
            }
        });
        boutonArreter.addActionListener(e -> {
            boutonArreter.setSelected(false);
            apercu.arreter();
        });

        JPanel ecoute = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        ecoute.setOpaque(false);
        ecoute.add(boutonEcouter);
        ecoute.add(boutonArreter);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = 0; c.insets = new Insets(0, 0, 14, 0); add(titre, c);
        c.gridy = 1; c.insets = new Insets(0, 0, 14, 0); c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.LINE_START; add(choixSon, c);
        c.gridy = 2; c.insets = new Insets(0, 0, 12, 0); c.fill = GridBagConstraints.HORIZONTAL; add(ecoute, c);
        c.gridy = 3; c.insets = new Insets(0, 0, 0, 0); add(statut, c);

        chargerSons();
        appliquerTextes();
    }

    // Recharge la liste (par exemple après l'ajout d'un son par l'administrateur)
    public void rafraichir() {
        chargerSons();
    }

    private void chargerSons() {
        enChargement = true;
        DefaultComboBoxModel<String> modele = new DefaultComboBoxModel<>();
        for (String nom : sons.sonsDisponibles()) {
            modele.addElement(nom);
        }
        choixSon.setModel(modele);

        String retenu = Session.estConnecte() ? preferences.sonDe(Session.getNom()) : null;
        choixSon.setSelectedItem(retenu != null && modele.getIndexOf(retenu) >= 0
                ? retenu : SonService.SON_PAR_DEFAUT);
        enChargement = false;
    }

    private void sonChoisi() {
        apercu.arreter();
        String nom = (String) choixSon.getSelectedItem();
        if (nom == null || !Session.estConnecte()) {
            return;
        }
        try {
            preferences.enregistrerSon(Session.getNom(), nom);
            statut.setText(TextesUtilisateur.t("son.enregistre"));
        } catch (RuntimeException e) {
            System.err.println("Son non enregistré : " + e.getMessage());
        }
    }

    private void appliquerTextes() {
        applyComponentOrientation(I18n.orientation());
        titre.setText(TextesUtilisateur.t("son.titre"));
        boutonEcouter.setText(TextesUtilisateur.t("son.ecouter"));
        boutonArreter.setText(TextesUtilisateur.t("son.arreter"));
        statut.setText(" ");
    }

    private String nomAffiche(String nom) {
        if (nom == null) {
            return "";
        }
        if (SonService.SON_PAR_DEFAUT.equals(nom)) {
            return TextesUtilisateur.t("son.defaut");
        }
        return nom.toLowerCase().endsWith(".wav") ? nom.substring(0, nom.length() - 4) : nom;
    }

    @Override
    public void removeNotify() {
        apercu.arreter();
        super.removeNotify();
    }
}
