package com.mosquetime.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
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
 * Tout compte connecté peut les consulter ; seul l'administrateur peut choisir celle qui
 * s'affiche sur l'écran.
 */
public class MosqueesPanel extends JPanel {

    private final MosqueeService service;
    private final Runnable apresChoix;

    private final DefaultListModel<Mosquee> modele = new DefaultListModel<>();
    private final JList<Mosquee> liste = new JList<>(modele);
    private final JLabel titre = new JLabel(" ", SwingConstants.CENTER);
    private final BoutonArrondi boutonAfficher = new BoutonArrondi(" ");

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

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bas.setOpaque(false);
        bas.add(boutonAfficher);

        add(titre, BorderLayout.NORTH);
        add(defilement, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);

        recharger();
        applyComponentOrientation(I18n.orientation());
        titre.setText(TextesUtilisateur.t("mosquees.titre"));
        boutonAfficher.setText(TextesUtilisateur.t("mosquees.afficher"));
    }

    public int nombreDeMosquees() {
        return modele.getSize();
    }

    private void recharger() {
        modele.clear();
        service.getMosquees().forEach(modele::addElement);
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
