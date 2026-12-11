package com.mosquetime.view;

import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;

import com.mosquetime.model.Langue;
import com.mosquetime.model.Priere;
import com.mosquetime.service.IqamaService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Style;

/**
 * Réglage du temps d'attente avant l'iqama (compte à rebours de l'écran d'attente).
 *
 *  - une ligne par prière : on choisit le nombre de minutes ;
 *  - une ligne « Toutes les prières » pour appliquer la même durée partout.
 *
 * Chaque changement est enregistré tout de suite dans iqama.json et pris en compte
 * à la prochaine prière, sans redémarrer l'application.
 * Ses textes sont dans ce fichier (français, anglais, arabe) : il se branche
 * dans l'administration sans rien ajouter à Traductions.java.
 */
public class ReglageAttentePanel extends JPanel {

    private static final Priere[] PRIERES = {
            Priere.FAJR, Priere.DHUHR, Priere.ASR, Priere.MAGHRIB, Priere.ISHA
    };
    private static final int MINUTES_MIN = 1;
    private static final int MINUTES_MAX = 120;

    private static final Color FOND_CHAMP = new Color(0x1F2D45);
    private static final Color ERREUR = new Color(0xFF6B5B);

    private static final Map<Langue, Map<String, String>> TEXTES = new EnumMap<>(Langue.class);

    static {
        TEXTES.put(Langue.FR, Map.of(
                "titre", "Temps d'attente avant l'iqama",
                "toutes", "Toutes les prières",
                "appliquer", "Appliquer",
                "min", "min",
                "enregistre", "Enregistré",
                "erreur", "Enregistrement impossible"));
        TEXTES.put(Langue.EN, Map.of(
                "titre", "Waiting time before the iqama",
                "toutes", "All prayers",
                "appliquer", "Apply",
                "min", "min",
                "enregistre", "Saved",
                "erreur", "Could not save"));
        TEXTES.put(Langue.AR, Map.of(
                "titre", "مدة الانتظار قبل الإقامة",
                "toutes", "جميع الصلوات",
                "appliquer", "تطبيق",
                "min", "د",
                "enregistre", "تم الحفظ",
                "erreur", "تعذر الحفظ"));
    }

    private final IqamaService service;

    private final JLabel titre = new JLabel(" ");
    private final JLabel labelToutes = etiquette();
    private final JSpinner spinnerToutes;
    private final BoutonArrondi boutonAppliquer = new BoutonArrondi(" ");
    private final JLabel statut = new JLabel(" ");

    private final Map<Priere, JLabel> labelsNoms = new EnumMap<>(Priere.class);
    private final Map<Priere, JSpinner> spinners = new EnumMap<>(Priere.class);
    private final java.util.List<JLabel> unites = new java.util.ArrayList<>();

    private boolean enChargement = false;
    private String cleStatut = null;
    private boolean statutErreur = false;

    public ReglageAttentePanel() {
        this(new IqamaService());
    }

    public ReglageAttentePanel(IqamaService service) {
        this.service = service;

        setLayout(new GridBagLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        titre.setFont(Style.MOYEN);
        titre.setForeground(Style.TEXTE);
        statut.setFont(Style.PETIT);

        spinnerToutes = creerSpinner(service.getDelaiMinutes(Priere.DHUHR));

        boutonAppliquer.setPreferredSize(new Dimension(130, 40));
        boutonAppliquer.addActionListener(e -> {
            boutonAppliquer.setSelected(false);
            appliquerATous();
        });

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.gridx = 0;
        c.gridwidth = 3;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 12, 0);
        add(titre, c);

        // Ligne « Toutes les prières » : un spinner et un bouton Appliquer
        c.gridwidth = 1;
        c.gridy = 1;
        c.insets = new Insets(0, 0, 14, 12);
        c.gridx = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; add(labelToutes, c);
        c.gridx = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE; add(spinnerToutes, c);
        c.gridx = 2; c.insets = new Insets(0, 0, 14, 0); add(boutonAppliquer, c);

        // Une ligne par prière
        int ligne = 2;
        for (Priere p : PRIERES) {
            JLabel nom = etiquette();
            JLabel unite = etiquette();
            JSpinner spinner = creerSpinner(service.getDelaiMinutes(p));
            spinner.addChangeListener(e -> {
                if (!enChargement) {
                    enregistrer(p, spinner);
                }
            });

            labelsNoms.put(p, nom);
            spinners.put(p, spinner);
            unites.add(unite);

            c.gridy = ligne++;
            c.insets = new Insets(0, 0, 8, 12);
            c.gridx = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; add(nom, c);
            c.gridx = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE; add(spinner, c);
            c.gridx = 2; c.insets = new Insets(0, 0, 8, 0); add(unite, c);
        }

        c.gridy = ligne;
        c.gridx = 0;
        c.gridwidth = 3;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 0, 0);
        add(statut, c);

        appliquerLangue();
        I18n.ajouterEcouteur(this::appliquerLangue);
    }

    // ---------- Actions ----------

    // Même durée pour les cinq prières
    private void appliquerATous() {
        int minutes = (Integer) spinnerToutes.getValue();
        try {
            for (Priere p : PRIERES) {
                service.setDelaiMinutes(p, minutes);
            }
            enChargement = true;
            for (Priere p : PRIERES) {
                spinners.get(p).setValue(minutes);
            }
            enChargement = false;
            afficherStatut("enregistre", false);
        } catch (RuntimeException e) {
            enChargement = false;
            afficherStatut("erreur", true);
        }
    }

    private void enregistrer(Priere priere, JSpinner spinner) {
        try {
            service.setDelaiMinutes(priere, (Integer) spinner.getValue());
            afficherStatut("enregistre", false);
        } catch (RuntimeException e) {
            // Valeur refusée : le champ revient à la dernière valeur enregistrée
            enChargement = true;
            spinner.setValue(service.getDelaiMinutes(priere));
            enChargement = false;
            afficherStatut("erreur", true);
        }
    }

    // ---------- Affichage ----------

    private void afficherStatut(String cle, boolean erreur) {
        cleStatut = cle;
        statutErreur = erreur;
        majStatut();
    }

    private void majStatut() {
        statut.setText(cleStatut == null ? " " : t(cleStatut));
        statut.setForeground(statutErreur ? ERREUR : Style.OR);
    }

    private void appliquerLangue() {
        applyComponentOrientation(I18n.orientation());

        // Les nombres se lisent toujours de gauche à droite
        spinnerToutes.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        for (JSpinner spinner : spinners.values()) {
            spinner.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        }

        titre.setText(t("titre"));
        labelToutes.setText(t("toutes"));
        boutonAppliquer.setText(t("appliquer"));
        for (Priere p : PRIERES) {
            labelsNoms.get(p).setText(I18n.nomPriere(p));
        }
        for (JLabel unite : unites) {
            unite.setText(t("min"));
        }
        majStatut();

        revalidate();
        repaint();
    }

    private static String t(String cle) {
        Map<String, String> textes = TEXTES.get(I18n.getLangue());
        String texte = (textes == null) ? null : textes.get(cle);
        return (texte != null) ? texte : TEXTES.get(Langue.FR).get(cle);
    }

    private static JLabel etiquette() {
        JLabel label = new JLabel(" ", SwingConstants.LEADING);
        label.setFont(Style.PETIT);
        label.setForeground(Style.TEXTE);
        return label;
    }

    private static JSpinner creerSpinner(int valeur) {
        int depart = Math.max(MINUTES_MIN, Math.min(MINUTES_MAX, valeur));
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(depart, MINUTES_MIN, MINUTES_MAX, 1));
        spinner.setFont(Style.PETIT);
        spinner.setPreferredSize(new Dimension(90, 36));

        // Champ de saisie sombre, comme le reste des paramètres
        JSpinner.DefaultEditor editeur = (JSpinner.DefaultEditor) spinner.getEditor();
        editeur.getTextField().setBackground(FOND_CHAMP);
        editeur.getTextField().setForeground(Style.TEXTE);
        editeur.getTextField().setCaretColor(Style.OR);
        editeur.getTextField().setHorizontalAlignment(SwingConstants.CENTER);
        return spinner;
    }
}
