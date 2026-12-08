package com.mosquetime.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.ComponentOrientation;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.ListCellRenderer;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import com.mosquetime.model.Langue;
import com.mosquetime.model.Verset;
import com.mosquetime.repository.VersetRepository;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.Style;

/**
 * Page « Tous les versets » : la liste complète, dans une zone qui défile.
 * Réservée aux comptes connectés : ouvrir(...) refuse un visiteur.
 * Les versets sont en arabe (toujours de droite à gauche) ; le titre et les boutons
 * suivent la langue de l'application.
 */
public class TousLesVersetsPanel extends JPanel {

    private static final Map<Langue, Map<String, String>> TEXTES = new EnumMap<>(Langue.class);

    static {
        TEXTES.put(Langue.FR, Map.of(
                "titre", "Tous les versets",
                "fermer", "Fermer",
                "connexion", "Connectez-vous pour voir tous les versets",
                "vide", "Aucun verset"));
        TEXTES.put(Langue.EN, Map.of(
                "titre", "All verses",
                "fermer", "Close",
                "connexion", "Sign in to see all verses",
                "vide", "No verses"));
        TEXTES.put(Langue.AR, Map.of(
                "titre", "جميع الآيات",
                "fermer", "إغلاق",
                "connexion", "سجّل الدخول لعرض جميع الآيات",
                "vide", "لا توجد آيات"));
    }

    private final DefaultListModel<Verset> modele = new DefaultListModel<>();
    private final JList<Verset> liste = new JList<>(modele);
    private final JLabel titre = new JLabel(" ", SwingConstants.CENTER);
    private final BoutonArrondi boutonFermer = new BoutonArrondi(" ");

    public TousLesVersetsPanel() {
        this(new VersetRepository().getTous(), null);
    }

    // fermer : action du bouton « Fermer » (null = pas de bouton)
    public TousLesVersetsPanel(List<Verset> versets, Runnable fermer) {

        setLayout(new BorderLayout(0, 14));
        setBackground(Style.FOND);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        titre.setFont(Style.TITRE);
        titre.setForeground(Style.OR);

        if (versets != null) {
            versets.forEach(modele::addElement);
        }

        liste.setBackground(Style.FOND);
        liste.setCellRenderer(new RenduVerset());
        liste.setFocusable(false);

        JScrollPane defilement = new JScrollPane(liste,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 50)));
        defilement.getViewport().setBackground(Style.FOND);
        defilement.getVerticalScrollBar().setUnitIncrement(20);

        // Quand la fenêtre change de taille, le texte se replie : les hauteurs sont recalculées
        defilement.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                liste.setFixedCellHeight(1);
                liste.setFixedCellHeight(-1);
            }
        });

        boutonFermer.setVisible(fermer != null);
        if (fermer != null) {
            boutonFermer.addActionListener(e -> {
                boutonFermer.setSelected(false);
                fermer.run();
            });
        }

        JPanel bas = new JPanel();
        bas.setOpaque(false);
        bas.add(boutonFermer);

        add(titre, BorderLayout.NORTH);
        add(defilement, BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);

        appliquerLangue();
        I18n.ajouterEcouteur(this::appliquerLangue);
    }

    // Nombre de versets affichés
    public int nombreDeVersets() {
        return modele.getSize();
    }

    private void appliquerLangue() {
        applyComponentOrientation(I18n.orientation());
        titre.setText(modele.isEmpty()
                ? t("titre") + " - " + t("vide")
                : t("titre") + " (" + modele.getSize() + ")");
        boutonFermer.setText(t("fermer"));
        revalidate();
        repaint();
    }

    // ---------- Ouverture réservée aux comptes connectés ----------

    public static void ouvrir(Component parent) {
        if (!Session.estConnecte()) {
            JOptionPane.showMessageDialog(parent, t("connexion"), t("titre"),
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window fenetre = (parent == null) ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog boite = new JDialog(fenetre, t("titre"), Dialog.ModalityType.APPLICATION_MODAL);
        boite.setContentPane(new TousLesVersetsPanel(new VersetRepository().getTous(), boite::dispose));
        boite.setSize(760, 620);
        boite.setLocationRelativeTo(parent);
        boite.setVisible(true);
    }

    private static String t(String cle) {
        Map<String, String> textes = TEXTES.get(I18n.getLangue());
        String texte = (textes == null) ? null : textes.get(cle);
        return (texte != null) ? texte : TEXTES.get(Langue.FR).get(cle);
    }

    // ---------- Une carte par verset ----------

    private static class RenduVerset extends JPanel implements ListCellRenderer<Verset> {

        private static final int MARGE = 6;      // espace entre deux cartes
        private static final int INTERIEUR = 16; // espace entre le bord de la carte et le texte
        private static final int LARGEUR_PAR_DEFAUT = 700;
        private static final int LARGEUR_MIN = 120;

        private final JTextPane texte = new JTextPane();
        private final JLabel reference = new JLabel(" ", SwingConstants.CENTER);
        private boolean selectionne;

        RenduVerset() {
            setLayout(new BorderLayout(0, 6));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(MARGE + INTERIEUR, MARGE + INTERIEUR,
                    MARGE + INTERIEUR, MARGE + INTERIEUR));

            texte.setOpaque(false);
            texte.setEditable(false);
            texte.setFont(new Font("Traditional Arabic", Font.PLAIN, 28));
            texte.setForeground(Style.TEXTE);
            // Les versets sont en arabe : toujours de droite à gauche
            texte.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

            reference.setFont(new Font("Traditional Arabic", Font.PLAIN, 20));
            reference.setForeground(Style.OR);
            reference.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

            add(texte, BorderLayout.CENTER);
            add(reference, BorderLayout.SOUTH);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Verset> liste, Verset verset,
                int index, boolean selection, boolean focus) {

            selectionne = selection;
            texte.setText(verset.getTexteArabe());
            centrer(texte);
            reference.setText("\uFD3F " + verset.getReference() + " \uFD3E");

            // La hauteur dépend de la largeur disponible (le texte se replie).
            // Si la liste n'a pas encore de largeur, on prend celle de la zone qui défile.
            int largeur = liste.getWidth();
            if (largeur <= 0 && liste.getParent() != null) {
                largeur = liste.getParent().getWidth();
            }
            if (largeur <= 0) {
                largeur = LARGEUR_PAR_DEFAUT;
            }
            int largeurTexte = largeur - 2 * (MARGE + INTERIEUR);
            texte.setSize(largeurTexte, Short.MAX_VALUE);
            int hauteur = texte.getPreferredSize().height
                    + reference.getPreferredSize().height + 6
                    + 2 * (MARGE + INTERIEUR);

            // La carte est mise à sa taille finale et ses éléments sont replacés tout de suite :
            // la liste réutilise ce composant pour toutes les lignes.
            // Largeur souhaitée petite : ainsi la liste épouse toujours la largeur de la fenêtre
            // (sinon une fenêtre étroite couperait les cartes au lieu de replier le texte).
            setPreferredSize(new Dimension(LARGEUR_MIN, hauteur));
            setSize(largeur, hauteur);
            doLayout();
            return this;
        }

        private static void centrer(JTextPane t) {
            StyledDocument doc = t.getStyledDocument();
            SimpleAttributeSet centre = new SimpleAttributeSet();
            StyleConstants.setAlignment(centre, StyleConstants.ALIGN_CENTER);
            doc.setParagraphAttributes(0, doc.getLength(), centre, false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0x1F2D45));
            g2.fillRoundRect(MARGE, MARGE, getWidth() - 2 * MARGE, getHeight() - 2 * MARGE, 22, 22);
            g2.setColor(selectionne ? Style.OR : new Color(255, 255, 255, 60));
            g2.drawRoundRect(MARGE, MARGE, getWidth() - 2 * MARGE - 1, getHeight() - 2 * MARGE - 1, 22, 22);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
