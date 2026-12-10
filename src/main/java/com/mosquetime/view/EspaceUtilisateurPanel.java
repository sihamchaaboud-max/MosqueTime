package com.mosquetime.view;

import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import com.mosquetime.model.Langue;
import com.mosquetime.service.PreferencesService;
import com.mosquetime.service.SonService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.SonAdhan;
import com.mosquetime.util.Style;

/**
 * « Mon espace » : réservé aux comptes connectés (invisible pour un visiteur).
 *  - choix du son de l'adhan parmi les sons disponibles, avec écoute ;
 *  - accès à la page « Tous les versets ».
 * Le choix du son est enregistré dans le compte (preferences.json).
 * Ce panneau s'affiche et se cache tout seul à la connexion et à la déconnexion.
 */
public class EspaceUtilisateurPanel extends JPanel {

    private static final Color FOND_CHAMP = new Color(0x1F2D45);

    private static final Map<Langue, Map<String, String>> TEXTES = new EnumMap<>(Langue.class);

    static {
        TEXTES.put(Langue.FR, Map.of(
                "titre", "Mon espace",
                "connecte", "Connecté : {0}",
                "son", "Son de l'adhan",
                "defaut", "Adhan par défaut",
                "ecouter", "Écouter",
                "arreter", "Arrêter",
                "versets", "Tous les versets",
                "enregistre", "Enregistré"));
        TEXTES.put(Langue.EN, Map.of(
                "titre", "My space",
                "connecte", "Signed in: {0}",
                "son", "Adhan sound",
                "defaut", "Default adhan",
                "ecouter", "Play",
                "arreter", "Stop",
                "versets", "All verses",
                "enregistre", "Saved"));
        TEXTES.put(Langue.AR, Map.of(
                "titre", "مساحتي",
                "connecte", "المستخدم : {0}",
                "son", "صوت الأذان",
                "defaut", "الأذان الافتراضي",
                "ecouter", "استماع",
                "arreter", "إيقاف",
                "versets", "جميع الآيات",
                "enregistre", "تم الحفظ"));
    }

    private final SonService sons;
    private final PreferencesService preferences;
    private final SonAdhan apercu;

    private final JLabel titre = new JLabel(" ");
    private final JLabel labelConnecte = new JLabel(" ");
    private final JLabel labelSon = new JLabel(" ");
    private final JComboBox<String> choixSon = new JComboBox<>();
    private final BoutonArrondi boutonEcouter = new BoutonArrondi(" ");
    private final BoutonArrondi boutonArreter = new BoutonArrondi(" ");
    private final BoutonArrondi boutonVersets = new BoutonArrondi(" ");
    private final JLabel statut = new JLabel(" ");

    private boolean enChargement = false;

    public EspaceUtilisateurPanel() {
        this(new SonService(), PreferencesService.partage(), new SonAdhan());
    }

    public EspaceUtilisateurPanel(SonService sons, PreferencesService preferences, SonAdhan apercu) {
        this.sons = sons;
        this.preferences = preferences;
        this.apercu = apercu;

        setLayout(new GridBagLayout());
        setOpaque(false);

        titre.setFont(Style.MOYEN);
        titre.setForeground(Style.OR);
        labelConnecte.setFont(Style.PETIT);
        labelConnecte.setForeground(Style.TEXTE);
        labelSon.setFont(Style.PETIT);
        labelSon.setForeground(Style.TEXTE);
        statut.setFont(Style.PETIT);
        statut.setForeground(Style.OR);

        choixSon.setFont(Style.PETIT);
        choixSon.setBackground(FOND_CHAMP);
        choixSon.setForeground(Style.TEXTE);
        choixSon.setPreferredSize(new Dimension(260, 38));
        choixSon.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> liste, Object valeur,
                    int index, boolean selection, boolean focus) {
                super.getListCellRendererComponent(liste, valeur, index, selection, focus);
                setText(nomAffiche((String) valeur));
                setBackground(selection ? Style.OR : FOND_CHAMP);
                setForeground(selection ? Color.BLACK : Style.TEXTE);
                return this;
            }
        });
        choixSon.addActionListener(e -> {
            if (!enChargement) {
                sonChoisi();
            }
        });

        boutonEcouter.setPreferredSize(new Dimension(130, 40));
        boutonArreter.setPreferredSize(new Dimension(130, 40));
        boutonVersets.setPreferredSize(new Dimension(280, 44));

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
        boutonVersets.addActionListener(e -> {
            boutonVersets.setSelected(false);
            TousLesVersetsPanel.ouvrir(this);
        });

        JPanel ecoute = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        ecoute.setOpaque(false);
        ecoute.add(boutonEcouter);
        ecoute.add(boutonArreter);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        int ligne = 0;
        c.gridy = ligne++; c.insets = new Insets(0, 0, 4, 0); add(titre, c);
        c.gridy = ligne++; c.insets = new Insets(0, 0, 14, 0); add(labelConnecte, c);
        c.gridy = ligne++; c.insets = new Insets(0, 0, 6, 0); add(labelSon, c);
        c.gridy = ligne++; c.insets = new Insets(0, 0, 10, 0); c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.LINE_START; add(choixSon, c);
        c.gridy = ligne++; c.insets = new Insets(0, 0, 14, 0); c.fill = GridBagConstraints.HORIZONTAL; add(ecoute, c);
        c.gridy = ligne++; c.insets = new Insets(0, 0, 8, 0); c.fill = GridBagConstraints.NONE; add(boutonVersets, c);
        c.gridy = ligne;   c.insets = new Insets(0, 0, 0, 0); c.fill = GridBagConstraints.HORIZONTAL; add(statut, c);

        actualiser();
        I18n.ajouterEcouteur(this::appliquerLangue);
        Session.ajouterEcouteur(() -> surEcran(this::actualiser));
    }

    // Recharge la liste des sons (par exemple après un ajout par l'administrateur)
    public void rafraichir() {
        chargerSons();
    }

    // ---------- Mise à jour ----------

    private void actualiser() {
        setVisible(Session.estConnecte());
        if (Session.estConnecte()) {
            chargerSons();
        } else {
            apercu.arreter();
        }
        appliquerLangue();
    }

    private void chargerSons() {
        enChargement = true;
        DefaultComboBoxModel<String> modele = new DefaultComboBoxModel<>();
        for (String nom : sons.sonsDisponibles()) {
            modele.addElement(nom);
        }
        choixSon.setModel(modele);

        String retenu = Session.estConnecte() ? preferences.sonDe(Session.getNom()) : null;
        if (retenu != null && modele.getIndexOf(retenu) >= 0) {
            choixSon.setSelectedItem(retenu);
        } else {
            choixSon.setSelectedItem(SonService.SON_PAR_DEFAUT);
        }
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
            statut.setText(t("enregistre"));
        } catch (RuntimeException e) {
            System.err.println("Son non enregistré : " + e.getMessage());
        }
    }

    private void appliquerLangue() {
        applyComponentOrientation(I18n.orientation());

        titre.setText(t("titre"));
        String compte = Session.getNom();
        labelConnecte.setText(compte == null ? " " : t("connecte").replace("{0}", compte));
        labelSon.setText(t("son"));
        boutonEcouter.setText(t("ecouter"));
        boutonArreter.setText(t("arreter"));
        boutonVersets.setText(t("versets"));
        statut.setText(" ");
        choixSon.repaint();

        revalidate();
        repaint();
    }

    private String nomAffiche(String nom) {
        if (nom == null) {
            return "";
        }
        if (SonService.SON_PAR_DEFAUT.equals(nom)) {
            return t("defaut");
        }
        return nom.toLowerCase().endsWith(".wav") ? nom.substring(0, nom.length() - 4) : nom;
    }

    private static void surEcran(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }

    @Override
    public void removeNotify() {
        apercu.arreter();
        super.removeNotify();
    }

    private static String t(String cle) {
        Map<String, String> textes = TEXTES.get(I18n.getLangue());
        String texte = (textes == null) ? null : textes.get(cle);
        return (texte != null) ? texte : TEXTES.get(Langue.FR).get(cle);
    }
}
