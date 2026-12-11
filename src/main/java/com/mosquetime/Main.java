package com.mosquetime;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

import com.mosquetime.controller.EcranController;
import com.mosquetime.controller.MosqueeController;
import com.mosquetime.model.Priere;
import com.mosquetime.repository.InvocationRepository;
import com.mosquetime.repository.VersetRepository;
import com.mosquetime.service.AdminService;
import com.mosquetime.service.AuthService;
import com.mosquetime.service.HoraireService;
import com.mosquetime.service.MosqueeService;
import com.mosquetime.service.PreferencesService;
import com.mosquetime.service.RotationService;
import com.mosquetime.util.Etat;
import com.mosquetime.util.Session;
import com.mosquetime.util.Style;
import com.mosquetime.util.SonAdhan;
import com.mosquetime.view.AdhanPanel;
import com.mosquetime.view.AdminDashboard;
import com.mosquetime.view.AnnoncesPanel;
import com.mosquetime.view.ComptesAdminPanel;
import com.mosquetime.view.TextesAdmin;
import com.mosquetime.view.ThemesPanel;
import com.mosquetime.view.VersetsPanel;
import com.mosquetime.view.AttentePanel;
import com.mosquetime.view.BarreUtilisateur;
import com.mosquetime.view.MosqueePanel;
import com.mosquetime.view.NormalPanel;
import com.mosquetime.view.ParametrePanel;
import com.mosquetime.view.ReglageAttentePanel;
import com.mosquetime.view.SonAdminPanel;
import com.mosquetime.view.PrierePanel;

/**
 * Point d'entrée de MosqueTime.
 * EcranController décide de l'état (NORMAL, ADHAN, ATTENTE, PRIERE) ;
 * Main change d'écran en conséquence et lance le son de l'adhan.
 */
public class Main {

    private static final String NORMAL = "NORMAL";
    private static final String ADHAN = "ADHAN";
    private static final String ATTENTE = "ATTENTE";
    private static final String PRIERE = "PRIERE";

    private static final boolean PLEIN_ECRAN = false;

    // Touches de démonstration : F2 = adhan, F3 = écran de prière
    private static final boolean MODE_DEMO = true;

    private static final DateTimeFormatter FORMAT_HEURE =
            DateTimeFormatter.ofPattern("HH:mm");

    private final CardLayout cartes = new CardLayout();
    private final JPanel zoneEcrans = new JPanel(cartes);

    private final EcranController controller = new EcranController();
    private final HoraireService horaireService = new HoraireService();

    // Un seul service pour l'écran principal et l'administration : un changement est visible tout de suite
    private final MosqueeService mosqueeService = new MosqueeService();
    private final NormalPanel normalPanel = new NormalPanel(controller, mosqueeService);
    private final AdhanPanel adhanPanel = new AdhanPanel();
    private final AttentePanel attentePanel = new AttentePanel();
    private final PrierePanel prierePanel = new PrierePanel();

    private final SonAdhan sonAdhan = new SonAdhan();
    private RotationService rotation;
    private AdminDashboard admin;
    private BarreUtilisateur barre;               // porte le service des comptes (peut être null)
    private boolean ecouteurAdminPose = false;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new Main().ouvrirFenetre();
            PreferencesService.partage().demarrer();
        });
    }

    private void ouvrirFenetre() {
        zoneEcrans.add(normalPanel, NORMAL);
        zoneEcrans.add(adhanPanel, ADHAN);
        zoneEcrans.add(attentePanel, ATTENTE);
        zoneEcrans.add(prierePanel, PRIERE);

        JFrame fenetre = new JFrame("MosqueTime");
        fenetre.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        fenetre.setLayout(new BorderLayout());
        fenetre.add(zoneEcrans, BorderLayout.CENTER);
        fenetre.setMinimumSize(new Dimension(900, 600));
        fenetre.setSize(1280, 760);
        fenetre.setLocationRelativeTo(null);

        if (PLEIN_ECRAN) {
            fenetre.setUndecorated(true);
            fenetre.setExtendedState(JFrame.MAXIMIZED_BOTH);
        }

        fenetre.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                arreterTout();
            }
        });

        fenetre.getRootPane().registerKeyboardAction(
                e -> {
                    arreterTout();
                    System.exit(0);
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        // F9 : administration, réservée à l'administrateur connecté
        fenetre.getRootPane().registerKeyboardAction(
                e -> ouvrirAdmin(),
                KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        if (MODE_DEMO) {
            fenetre.getRootPane().registerKeyboardAction(
                    e -> {
                        if (controller.getEtat() == Etat.NORMAL) {
                            controller.declencherAdhan(Priere.DHUHR);
                        }
                    },
                    KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);

            fenetre.getRootPane().registerKeyboardAction(
                    e -> controller.declencherPriere(),
                    KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
        }

        controller.setSurMiseAJour(this::rafraichir);
        controller.setSurChangementEtat(this::surChangementEtat);

        rotation = new RotationService(
                new VersetRepository(),
                new InvocationRepository(),
                v -> {
                    normalPanel.getContenuPanel().afficherVerset(v);
                    adhanPanel.getContenuPanel().afficherVerset(v);
                    attentePanel.getContenuPanel().afficherVerset(v);
                },
                i -> {
                    normalPanel.getContenuPanel().afficherInvocation(i);
                    adhanPanel.getContenuPanel().afficherInvocation(i);
                    attentePanel.getContenuPanel().afficherInvocation(i);
                });

        cartes.show(zoneEcrans, NORMAL);

        // Icônes de compte et de menu (connexion / inscription)
        barre = BarreUtilisateur.installer(fenetre, normalPanel, mosqueeService,
                normalPanel::actualiserNomMosquee, normalPanel::actualiserFond);
        if (barre != null) {
            barre.setActionAdministration(this::ouvrirAdmin);
        }

        fenetre.setVisible(true);

        controller.demarrer();
        rotation.demarrer();
    }

    private void ouvrirAdmin() {
        // Seul l'administrateur (le premier compte créé), connecté, ouvre l'administration
        if (!Session.estAdmin()) {
            JOptionPane.showMessageDialog(null, TextesAdmin.t("acces.refuse"),
                    "MosqueTime", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!ecouteurAdminPose) {
            ecouteurAdminPose = true;
            // Si l'administrateur se déconnecte, la fenêtre d'administration se ferme
            Session.ajouterEcouteur(() -> SwingUtilities.invokeLater(() -> {
                if (!Session.estAdmin() && admin != null) {
                    admin.dispose();
                }
            }));
        }
        if (admin != null && admin.isDisplayable()) {
            admin.toFront();
            return;
        }
        admin = new AdminDashboard();
        admin.ajouterOnglet("Mosquées",
                new MosqueePanel(new MosqueeController(mosqueeService), normalPanel::setNomMosquee));
        admin.ajouterOnglet("Paramètres", new ParametrePanel());

        // Temps d'attente de l'iqama : réservé à l'administrateur (cette fenêtre l'est déjà)
        JPanel zoneIqama = new JPanel(new BorderLayout());
        zoneIqama.setBackground(Style.FOND);
        zoneIqama.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        zoneIqama.add(new ReglageAttentePanel(), BorderLayout.NORTH);
        admin.ajouterOnglet("Iqama", zoneIqama);
        admin.ajouterOnglet("Sons", new SonAdminPanel());

        // Versets, annonces et thèmes : un seul AdminService partagé par les trois onglets
        AdminService contenu = new AdminService();
        VersetsPanel versets = new VersetsPanel(contenu, rotation::recharger);
        admin.ajouterOnglet(TextesAdmin.t("onglet.versets"), versets);
        admin.ajouterOnglet(TextesAdmin.t("onglet.annonces"), new AnnoncesPanel(contenu));
        admin.ajouterOnglet(TextesAdmin.t("onglet.themes"), new ThemesPanel(contenu, versets::recharger));

        // Comptes : activer ou désactiver les autres comptes (même service que la barre de connexion)
        if (barre != null) {
            AuthService auth = barre.getAuth();
            JPanel zoneComptes = new JPanel(new BorderLayout());
            zoneComptes.setBackground(Style.FOND);
            zoneComptes.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
            zoneComptes.add(new ComptesAdminPanel(auth), BorderLayout.CENTER);
            admin.ajouterOnglet(TextesAdmin.t("onglet.comptes"), zoneComptes);
        }
        admin.setVisible(true);
    }

    private void rafraichir() {
        normalPanel.rafraichir();
        if (controller.getEtat() == Etat.ATTENTE) {
            attentePanel.setTempsRestant((int) controller.getSecondesRestantes());
        }
    }

    private void surChangementEtat(Etat etat) {
        Priere priere = controller.getPriereCourante();

        switch (etat) {
            case NORMAL -> {
                sonAdhan.arreter();
                cartes.show(zoneEcrans, NORMAL);
            }
            case ADHAN -> {
                // Le nom s'affiche dans la langue choisie (traduit par AdhanPanel)
                adhanPanel.setPriere(priere, heureDe(priere));
                cartes.show(zoneEcrans, ADHAN);
                sonAdhan.jouer(controller::terminerAdhan);
            }
            case ATTENTE -> {
                sonAdhan.arreter();
                attentePanel.setPriere(priere);
                attentePanel.setTempsRestant((int) controller.getSecondesRestantes());
                cartes.show(zoneEcrans, ATTENTE);
            }
            case PRIERE -> {
                sonAdhan.arreter();
                cartes.show(zoneEcrans, PRIERE);
            }
        }
    }

    private String heureDe(Priere priere) {
        return horaireService.horaireDuJour()
                .map(h -> h.getHeure(priere))
                .map(t -> t.format(FORMAT_HEURE))
                .orElse("");
    }

    private void arreterTout() {
        controller.arreter();
        sonAdhan.arreter();
        if (rotation != null) {
            rotation.arreter();
        }
    }
}