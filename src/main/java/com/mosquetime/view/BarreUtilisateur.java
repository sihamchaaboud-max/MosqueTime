package com.mosquetime.view;

import java.awt.AWTEvent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.HierarchyEvent;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.mosquetime.model.Langue;
import com.mosquetime.service.ApparenceService;
import com.mosquetime.service.AuthService;
import com.mosquetime.service.MosqueeService;
import com.mosquetime.service.PreferencesService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.Style;
import com.mosquetime.util.TextesUtilisateur;

/**
 * Les deux icônes de l'écran principal :
 *  - l'icône de COMPTE : inscription ou connexion, puis « Mon compte » une fois connecté ;
 *  - l'icône de MENU (visible seulement une fois connecté) : versets, mosquées, langue,
 *    son de l'adhan, fond d'écran, mon compte, déconnexion.
 *
 * Les icônes flottent au-dessus de l'écran principal et disparaissent pendant l'adhan et
 * l'attente. Une personne connectée est déconnectée après 10 minutes sans activité.
 *
 * Branchement dans Main, une seule ligne avant fenetre.setVisible(true) :
 *   BarreUtilisateur.installer(fenetre, normalPanel, mosqueeService,
 *           normalPanel::actualiserNomMosquee, normalPanel::actualiserFond);
 */
public final class BarreUtilisateur {

    private static final int MARGE_X = 40;
    private static final int MARGE_Y = 25;
    private static final long DELAI_INACTIVITE_MS = 10 * 60 * 1000L;
    private static final Color FOND_MENU = new Color(0x1F2D45);

    private final AuthService auth;
    private final MosqueeService mosquees;
    private final Runnable apresMosquee;
    private final Runnable apresFond;

    private final BoutonIcone boutonCompte = new BoutonIcone(BoutonIcone.Type.COMPTE);
    private final BoutonIcone boutonMenu = new BoutonIcone(BoutonIcone.Type.MENU);
    private final JPanel icones = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
    private final Surcouche surcouche;

    private Runnable actionAdministration;          // ouvre la fenêtre d'administration (peut être null)

    private volatile long derniereActivite = System.currentTimeMillis();

    // Le service des comptes (partagé avec l'administration)
    public AuthService getAuth() {
        return auth;
    }

    // ---------- Installation ----------

    /** Ajoute les icônes à la fenêtre. Si les comptes sont illisibles, l'application reste utilisable sans eux. */
    public static BarreUtilisateur installer(JFrame fenetre, Component ecranNormal,
            MosqueeService mosquees, Runnable apresMosquee, Runnable apresFond) {

        AuthService auth;
        try {
            auth = new AuthService();
        } catch (RuntimeException e) {
            System.err.println("Comptes indisponibles : " + e.getMessage());
            return null;
        }

        PreferencesService.partage().demarrer();      // applique la langue du compte à la connexion

        BarreUtilisateur barre = construire(fenetre.getContentPane(), ecranNormal, auth,
                mosquees, apresMosquee, apresFond);
        fenetre.setContentPane(barre.surcouche);
        fenetre.revalidate();
        barre.demarrerSurveillance();
        return barre;
    }

    // Construit les icônes au-dessus du contenu donné (séparé de installer pour pouvoir tester)
    public static BarreUtilisateur construire(Container contenu, Component ecranNormal,
            AuthService auth, MosqueeService mosquees, Runnable apresMosquee, Runnable apresFond) {
        return new BarreUtilisateur(contenu, ecranNormal, auth, mosquees, apresMosquee, apresFond);
    }

    private BarreUtilisateur(Container contenu, Component ecranNormal, AuthService auth,
            MosqueeService mosquees, Runnable apresMosquee, Runnable apresFond) {
        this.auth = auth;
        this.mosquees = mosquees;
        this.apresMosquee = apresMosquee;
        this.apresFond = apresFond;

        icones.setOpaque(false);
        icones.add(boutonCompte);
        icones.add(boutonMenu);
        icones.setVisible(false);

        surcouche = new Surcouche(contenu, icones);

        boutonCompte.addActionListener(e -> {
            if (Session.estConnecte()) {
                ouvrirCompte();
            } else {
                ouvrirConnexion();
            }
        });
        boutonMenu.addActionListener(e -> construireMenu().show(boutonMenu, 0, boutonMenu.getHeight()));

        // Les icônes ne s'affichent que sur l'écran principal (pas pendant l'adhan ni l'attente)
        ecranNormal.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                icones.setVisible(ecranNormal.isShowing());
            }
        });

        Session.ajouterEcouteur(() -> surEcran(this::actualiser));
        I18n.ajouterEcouteur(() -> surEcran(this::actualiser));
        actualiser();
    }

    // Branche l'ouverture de la fenêtre d'administration (versets, annonces, thèmes, comptes, sons)
    public void setActionAdministration(Runnable action) {
        this.actionAdministration = action;
    }

    public JComponent getSurcouche() {
        return surcouche;
    }

    // Affiche ou cache les deux icônes (elles suivent déjà l'écran principal automatiquement)
    public void afficherIcones(boolean visibles) {
        icones.setVisible(visibles);
    }

    public boolean menuEstVisible() {
        return boutonMenu.isVisible();
    }

    public String infoBulleCompte() {
        return boutonCompte.getToolTipText();
    }

    // ---------- Menu ----------

    public JPopupMenu construireMenu() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(FOND_MENU);
        menu.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 70)));

        ajouter(menu, "menu.versets", () -> TousLesVersetsPanel.ouvrir(surcouche));
        ajouter(menu, "menu.mosquees", this::ouvrirMosquees);
        ajouter(menu, "menu.langue", this::ouvrirLangue);
        ajouter(menu, "menu.son", this::ouvrirSon);
        ajouter(menu, "menu.fond", this::ouvrirFond);
        ajouter(menu, "menu.mon_compte", this::ouvrirCompte);

        // Réservé à l'administrateur : temps d'attente de l'iqama et sons de l'adhan
        if (Session.estAdmin()) {
            menu.addSeparator();
            if (actionAdministration != null) {
                ajouter(menu, "menu.administration", actionAdministration);
            }
            ajouter(menu, "menu.attente", this::ouvrirAttente);      
            ajouter(menu, "menu.sons_admin", this::ouvrirSonsAdmin); 
            ajouter(menu, "menu.sync_horaires", this::ouvrirSyncHoraires);
        }

        menu.addSeparator();
        ajouter(menu, "menu.deconnexion", auth::deconnecter);

        menu.applyComponentOrientation(I18n.orientation());
        return menu;
    }

    private void ajouter(JPopupMenu menu, String cle, Runnable action) {
        JMenuItem item = new JMenuItem(TextesUtilisateur.t(cle));
        item.setFont(Style.PETIT);
        item.setOpaque(true);
        item.setBackground(FOND_MENU);
        item.setForeground(Style.TEXTE);
        item.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        item.getModel().addChangeListener(e -> {
            boolean arme = item.getModel().isArmed();
            item.setBackground(arme ? Style.OR : FOND_MENU);
            item.setForeground(arme ? Color.BLACK : Style.TEXTE);
        });
        item.addActionListener(e -> action.run());
        menu.add(item);
    }

    // ---------- Fenêtres ----------

    private void ouvrirConnexion() {
        String cle = auth.aucunCompte() ? "auth.titre_inscription" : "auth.titre_connexion";
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t(cle), fermer -> new AuthPanel(auth, fermer));
    }

    private void ouvrirCompte() {
        if (!Session.estConnecte()) {
            return;
        }
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t("menu.mon_compte"),
                fermer -> new ComptePanel(auth, fermer));
    }

    private void ouvrirMosquees() {
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t("menu.mosquees"),
                fermer -> new MosqueesPanel(mosquees, apresMosquee));
    }

    private void ouvrirLangue() {
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t("menu.langue"), PanneauLangue::new);
    }

    private void ouvrirSon() {
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t("menu.son"), fermer -> new SonPanel());
    }

    private void ouvrirAttente() {
        if (!Session.estAdmin()) {
            return;
        }
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t("menu.attente"),
                fermer -> new ReglageAttentePanel());
    }

    private void ouvrirSonsAdmin() {
        if (!Session.estAdmin()) {
            return;
        }
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t("menu.sons_admin"),
                fermer -> new SonAdminPanel());
    }

    private void ouvrirSyncHoraires() {
        if (!Session.estAdmin()) {
            return;
        }
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t("menu.sync_horaires"),
                fermer -> new SynchroHorairesPanel(mosquees));
    }

    private void ouvrirFond() {
        Dialogues.ouvrir(surcouche, TextesUtilisateur.t("menu.fond"),
                fermer -> new ApparencePanel(new ApparenceService(), apresFond));
    }

    // ---------- Mise à jour ----------

    private void actualiser() {
        boolean connecte = Session.estConnecte();

        boutonMenu.setVisible(connecte);
        boutonCompte.setActif(connecte);
        boutonCompte.setToolTipText(connecte
                ? Session.getNom()
                : TextesUtilisateur.t(auth.aucunCompte() ? "auth.titre_inscription" : "auth.titre_connexion"));
        boutonMenu.setToolTipText(TextesUtilisateur.t("menu.titre"));

        // Les icônes se placent du côté « début » : à gauche, ou à droite en arabe
        surcouche.setComponentOrientation(I18n.orientation());
        icones.applyComponentOrientation(I18n.orientation());
        surcouche.revalidate();
        surcouche.repaint();
    }

    private static void surEcran(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }

    // ---------- Déconnexion après inactivité ----------

    private void demarrerSurveillance() {
        Toolkit.getDefaultToolkit().addAWTEventListener(
                e -> derniereActivite = System.currentTimeMillis(),
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.KEY_EVENT_MASK);

        new Timer(15_000, e -> {
            if (Session.estConnecte()
                    && System.currentTimeMillis() - derniereActivite > DELAI_INACTIVITE_MS) {
                auth.deconnecter();
            }
        }).start();
    }

    // ---------- Disposition : les icônes flottent au-dessus du contenu ----------

    private static class Surcouche extends JLayeredPane {

        private final Container contenu;
        private final JComponent icones;

        Surcouche(Container contenu, JComponent icones) {
            this.contenu = contenu;
            this.icones = icones;
            add(contenu, JLayeredPane.DEFAULT_LAYER);
            add(icones, JLayeredPane.PALETTE_LAYER);
        }

        @Override
        public void doLayout() {
            contenu.setBounds(0, 0, getWidth(), getHeight());
            Dimension p = icones.getPreferredSize();
            int x = getComponentOrientation().isLeftToRight()
                    ? MARGE_X
                    : getWidth() - MARGE_X - p.width;
            icones.setBounds(x, MARGE_Y, p.width, p.height);
        }

        @Override
        public Dimension getPreferredSize() {
            return contenu.getPreferredSize();
        }

        @Override
        public Dimension getMinimumSize() {
            return contenu.getMinimumSize();
        }
    }

    // ---------- Choix de la langue ----------

    private static class PanneauLangue extends JPanel {

        private final java.util.Map<Langue, BoutonArrondi> boutons = new java.util.EnumMap<>(Langue.class);
        private final JLabel titre = new JLabel(" ", SwingConstants.CENTER);

        PanneauLangue(Runnable fermer) {
            setLayout(new GridBagLayout());
            setOpaque(false);

            titre.setFont(Style.TITRE);
            titre.setForeground(Style.OR);

            JPanel ligne = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
            ligne.setOpaque(false);
            for (Langue langue : Langue.values()) {
                BoutonArrondi b = new BoutonArrondi(langue.getNomAffiche());
                b.setPreferredSize(new Dimension(150, 50));
                b.addActionListener(e -> {
                    I18n.changerLangue(langue);
                    majSelection();
                });
                boutons.put(langue, b);
                ligne.add(b);
            }

            BoutonArrondi fermerBouton = new BoutonArrondi(TextesUtilisateur.t("commun.fermer"));
            fermerBouton.setPreferredSize(new Dimension(160, 44));
            fermerBouton.addActionListener(e -> {
                fermerBouton.setSelected(false);
                fermer.run();
            });

            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.gridy = 0; c.insets = new Insets(0, 0, 18, 0); add(titre, c);
            c.gridy = 1; c.insets = new Insets(0, 0, 22, 0); add(ligne, c);
            c.gridy = 2; c.insets = new Insets(0, 0, 0, 0); c.fill = GridBagConstraints.NONE; add(fermerBouton, c);

            majSelection();
        }

        private void majSelection() {
            titre.setText(TextesUtilisateur.t("langue.titre"));
            for (java.util.Map.Entry<Langue, BoutonArrondi> e : boutons.entrySet()) {
                e.getValue().setSelected(e.getKey() == I18n.getLangue());
            }
        }
    }
}