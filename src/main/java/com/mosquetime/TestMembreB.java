package com.mosquetime;

import java.awt.Component;
import java.awt.Container;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

import com.mosquetime.model.Langue;
import com.mosquetime.model.Mosquee;
import com.mosquetime.model.PreferencesUtilisateur;
import com.mosquetime.model.Role;
import com.mosquetime.model.Utilisateur;
import com.mosquetime.model.Verset;
import com.mosquetime.repository.MosqueeRepository;
import com.mosquetime.repository.PreferencesRepository;
import com.mosquetime.repository.UtilisateurRepository;
import com.mosquetime.service.AuthException;
import com.mosquetime.service.AuthService;
import com.mosquetime.service.MosqueeService;
import com.mosquetime.service.PreferencesService;
import com.mosquetime.service.SonService;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;
import com.mosquetime.util.SonAdhan;
import com.mosquetime.util.TextesUtilisateur;
import com.mosquetime.view.AuthPanel;
import com.mosquetime.view.BarreUtilisateur;
import com.mosquetime.view.MosqueesPanel;
import com.mosquetime.view.SonPanel;
import com.mosquetime.view.TousLesVersetsPanel;

/**
 * Vérifie la partie « utilisateur » : session et rôles, comptes et mots de passe, préférences
 * par compte, sons d'adhan, connexion et menu, mosquées et page des versets.
 * Aucun fichier de l'application n'est modifié (dossier temporaire, comptes et préférences
 * en mémoire) et aucun son n'est joué.
 *
 * Lancer : mvn compile exec:java "-Dexec.mainClass=com.mosquetime.TestMembreB"
 */
public class TestMembreB {

    private static int echecs = 0;
    private static int reussis = 0;

    public static void main(String[] args) throws Exception {

        Langue langueDepart = I18n.getLangue();
        Path temp = Files.createTempDirectory("sons-test");

        try {
            testSession();
            testPreferences();
            testSons(temp);
            testAuthentification();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    testTextes();
                    testPanneauConnexion();
                    testBarreEtMenu();
                    testMosquees();
                    testPanneauSon(temp);
                    testPageVersets();
                } catch (Exception e) {
                    e.printStackTrace();
                    verifier(false, "exception dans les tests d'écran : " + e);
                }
            });
        } finally {
            Session.deconnecter();
            I18n.changerLangue(langueDepart);
            supprimer(temp);
        }

        System.out.println();
        System.out.println(reussis + " contrôles réussis, " + echecs + " échec(s)");
        System.exit(echecs == 0 ? 0 : 1);
    }

    // ---------- Session et rôles ----------

    private static void testSession() {
        Session.deconnecter();
        verifier(Session.getRole() == Role.VISITEUR && !Session.estConnecte() && Session.getNom() == null,
                "sans connexion : VISITEUR, personne n'est connecté");

        int[] appels = {0};
        Session.ajouterEcouteur(() -> appels[0]++);

        Session.connecter("ali", Role.UTILISATEUR);
        verifier(Session.estConnecte() && !Session.estAdmin() && "ali".equals(Session.getNom()),
                "un utilisateur connecté n'est pas administrateur");
        Session.connecter("sara", Role.ADMIN);
        verifier(Session.estAdmin(), "un administrateur est reconnu");
        Session.deconnecter();
        verifier(Session.getRole() == Role.VISITEUR && appels[0] == 3, "déconnexion : retour VISITEUR, 3 notifications");

        verifier(refuse(() -> Session.connecter("ali", Role.VISITEUR)), "connecter avec le rôle VISITEUR est refusé");
        verifier(refuse(() -> Session.connecter("  ", Role.UTILISATEUR)), "un nom de compte vide est refusé");
        verifier(!Session.estConnecte(), "aucune session créée après ces refus");
    }

    // ---------- Comptes, mots de passe, rôles ----------

    private static void testAuthentification() throws Exception {
        Session.deconnecter();
        MemoireUtilisateurs depot = new MemoireUtilisateurs();
        AuthService auth = new AuthService(depot, 1000, 3, 300);      // 3 essais, blocage de 0,3 s

        verifier(auth.aucunCompte(), "au départ : aucun compte");
        verifier(auth.inscrire("Sara", "secret1", "secret1") == Role.ADMIN, "le premier compte est administrateur");
        verifier(auth.inscrire("ali", "motdepasse", "motdepasse") == Role.UTILISATEUR, "les suivants sont utilisateurs");
        verifier(!auth.aucunCompte(), "ensuite : des comptes existent");

        String brut = depot.texteBrut();
        verifier(!brut.contains("secret1") && !brut.contains("motdepasse"),
                "les mots de passe ne sont pas enregistrés en clair");
        verifier(depot.contenu.get(0).getHash().length() > 20 && depot.contenu.get(0).getSel().length() > 10
                && !depot.contenu.get(0).getHash().equals(depot.contenu.get(1).getHash()),
                "chaque compte a son sel et son empreinte");

        verifier(erreurAuth(() -> auth.inscrire("SARA", "autrepass", "autrepass"), "auth.erreur_existe"),
                "identifiant déjà pris (sans tenir compte des majuscules)");
        verifier(erreurAuth(() -> auth.inscrire("ab", "secret1", "secret1"), "auth.erreur_login"), "identifiant trop court");
        verifier(erreurAuth(() -> auth.inscrire("a b c", "secret1", "secret1"), "auth.erreur_login"), "espaces refusés dans l'identifiant");
        verifier(erreurAuth(() -> auth.inscrire("nouveau", "12345", "12345"), "auth.erreur_mdp_court"), "mot de passe trop court");
        verifier(erreurAuth(() -> auth.inscrire("nouveau", "secret1", "secret2"), "auth.erreur_mdp_diff"), "confirmation différente");
        verifier(depot.contenu.size() == 2, "aucun compte créé après ces refus");

        // Connexion
        auth.connecter("sara", "secret1");
        verifier(Session.estAdmin() && "Sara".equals(Session.getNom()), "connexion de l'administrateur (identifiant sans casse)");
        auth.deconnecter();
        verifier(!Session.estConnecte(), "déconnexion");

        verifier(erreurAuth(() -> auth.connecter("sara", "faux-mdp"), "auth.erreur_identifiants"), "mauvais mot de passe refusé");
        verifier(erreurAuth(() -> auth.connecter("inconnu", "secret1"), "auth.erreur_identifiants"),
                "identifiant inconnu : même message que pour un mauvais mot de passe");
        verifier(!Session.estConnecte(), "aucune session après un échec");

        // Blocage après 3 échecs
        for (int i = 0; i < 3; i++) {
            erreurAuth(() -> auth.connecter("ali", "mauvais"), "auth.erreur_identifiants");
        }
        verifier(erreurAuth(() -> auth.connecter("ali", "motdepasse"), "auth.erreur_bloque"),
                "après 3 échecs, même le bon mot de passe est refusé un moment");
        Thread.sleep(400);
        auth.connecter("ali", "motdepasse");
        verifier(Session.getRole() == Role.UTILISATEUR, "le blocage se lève ensuite");
        auth.deconnecter();

        // Droits : un utilisateur ne change jamais son rôle ni celui des autres
        auth.connecter("ali", "motdepasse");
        verifier(erreurAuth(() -> auth.lister(), "auth.erreur_droits"), "un utilisateur ne voit pas la liste des comptes");
        verifier(erreurAuth(() -> auth.changerRole("ali", Role.ADMIN), "auth.erreur_droits"),
                "un utilisateur ne peut pas se promouvoir administrateur");
        verifier(erreurAuth(() -> auth.changerRole("sara", Role.UTILISATEUR), "auth.erreur_droits"),
                "un utilisateur ne peut pas rétrograder un administrateur");
        verifier(erreurAuth(() -> auth.changerActif("sara", false), "auth.erreur_droits"),
                "un utilisateur ne peut pas désactiver un compte");
        verifier(Session.getRole() == Role.UTILISATEUR, "son rôle n'a pas changé");

        // Mon mot de passe
        verifier(erreurAuth(() -> auth.changerMotDePasse("faux", "nouveau1", "nouveau1"), "compte.erreur_ancien"),
                "changer le mot de passe : l'ancien doit être correct");
        verifier(erreurAuth(() -> auth.changerMotDePasse("motdepasse", "court", "court"), "auth.erreur_mdp_court"),
                "nouveau mot de passe trop court refusé");
        verifier(erreurAuth(() -> auth.changerMotDePasse("motdepasse", "nouveau1", "nouveau2"), "auth.erreur_mdp_diff"),
                "confirmation différente refusée");
        auth.changerMotDePasse("motdepasse", "nouveau1", "nouveau1");
        auth.deconnecter();
        verifier(erreurAuth(() -> auth.connecter("ali", "motdepasse"), "auth.erreur_identifiants"),
                "l'ancien mot de passe ne marche plus");
        auth.connecter("ali", "nouveau1");
        verifier(Session.estConnecte(), "le nouveau mot de passe marche");
        auth.deconnecter();
        verifier(erreurAuth(() -> auth.changerMotDePasse("a", "nouveau1", "nouveau1"), "auth.erreur_connexion"),
                "changer un mot de passe sans être connecté est refusé");

        // L'administrateur gère les AUTRES comptes
        auth.connecter("sara", "secret1");
        verifier(auth.lister().size() == 2, "l'administrateur voit les comptes");
        verifier(erreurAuth(() -> auth.changerRole("ali", Role.ADMIN), "auth.erreur_un_seul_admin"),
                "un seul administrateur : on ne peut pas en promouvoir un autre");
        verifier(auth.lister().get(1).getRole() == Role.UTILISATEUR, "le second compte reste utilisateur");
        verifier(erreurAuth(() -> auth.changerRole("sara", Role.UTILISATEUR), "auth.erreur_soi"),
                "même un administrateur ne change pas son propre rôle");
        verifier(erreurAuth(() -> auth.changerActif("sara", false), "auth.erreur_soi"),
                "ni ne désactive son propre compte");
        verifier(erreurAuth(() -> auth.changerRole("ali", Role.VISITEUR), "auth.erreur_droits"),
                "le rôle VISITEUR ne peut pas être attribué à un compte");
        verifier(erreurAuth(() -> auth.changerRole("fantome", Role.ADMIN), "auth.erreur_introuvable"),
                "compte inexistant");

        auth.changerActif("ali", false);
        auth.deconnecter();
        verifier(erreurAuth(() -> auth.connecter("ali", "nouveau1"), "auth.erreur_desactive"),
                "un compte désactivé ne peut pas se connecter");
        auth.connecter("sara", "secret1");
        auth.changerActif("ali", true);
        auth.deconnecter();
        auth.connecter("ali", "nouveau1");
        verifier(Session.estConnecte(), "un compte réactivé se connecte de nouveau");
        auth.deconnecter();

        // Les comptes survivent à un redémarrage
        AuthService relu = new AuthService(depot, 1000, 3, 300);
        relu.connecter("sara", "secret1");
        verifier(Session.estAdmin(), "après un redémarrage : les comptes et mots de passe sont retrouvés");
        relu.deconnecter();

        // Fichier des comptes illisible : on s'arrête au lieu de permettre un nouveau « premier compte »
        boolean arret = false;
        try {
            new AuthService(new UtilisateurRepository() {
                @Override
                public List<Utilisateur> charger() {
                    throw new IllegalStateException("illisible");
                }
            }, 1000, 3, 300);
        } catch (IllegalStateException e) {
            arret = true;
        }
        verifier(arret, "fichier des comptes illisible : arrêt (personne ne peut devenir administrateur)");
    }

    // ---------- Préférences par compte ----------

    private static void testPreferences() {
        // Comptes de ce test : noms à part, car l'écouteur de connexion reste actif pour la suite
        MemoireRepository depot = new MemoireRepository();
        PreferencesService service = new PreferencesService(depot);

        service.enregistrerSon("pref.ali", "ali.wav");
        service.enregistrerSon("pref.fatima", "fatima.wav");
        service.enregistrerLangue("pref.ali", Langue.AR);
        verifier("ali.wav".equals(service.sonDe("pref.ali")) && "fatima.wav".equals(service.sonDe("pref.fatima")),
                "deux comptes ne partagent pas leur son");
        verifier(service.langueDe("pref.fatima") == null, "la langue d'ali n'est pas celle de fatima");

        PreferencesService relu = new PreferencesService(depot);
        verifier("ali.wav".equals(relu.sonDe("pref.ali")) && relu.langueDe("pref.ali") == Langue.AR,
                "les choix sont retrouvés après un redémarrage");
        verifier(refuse(() -> service.enregistrerSon("", "x.wav")), "enregistrer sans compte est refusé");

        List<String> fonds = new ArrayList<>();
        service.setApplicateurFond(fonds::add);
        service.enregistrerFond("pref.ali", "fond_nuit.jpg");
        service.demarrer();
        service.demarrer();

        I18n.changerLangue(Langue.FR);
        Session.connecter("pref.ali", Role.UTILISATEUR);
        verifier(I18n.getLangue() == Langue.AR, "à la connexion, la langue du compte est appliquée");
        verifier(fonds.equals(List.of("fond_nuit.jpg")), "à la connexion, le fond du compte est demandé");

        I18n.changerLangue(Langue.EN);
        verifier(service.langueDe("pref.ali") == Langue.EN, "un compte connecté qui change la langue la retient");

        Session.deconnecter();
        I18n.changerLangue(Langue.FR);
        verifier(service.langueDe("pref.ali") == Langue.EN, "un visiteur qui change la langue ne modifie aucun compte");
        Session.deconnecter();
    }

    // ---------- Sons ----------

    private static void testSons(Path temp) throws Exception {
        Path dossier = temp.resolve("sons");
        PreferencesService prefs = new PreferencesService(new MemoireRepository());
        SonService sons = new SonService(dossier, prefs);

        verifier(sons.sonsDisponibles().equals(List.of(SonService.SON_PAR_DEFAUT)),
                "dossier vide : seul le son par défaut est proposé");

        // Seul l'administrateur gère les sons
        File essai = creerWav(temp.resolve("essai.wav"));
        Session.deconnecter();
        verifier(erreurDroits(() -> sons.ajouterSon(essai)), "visiteur : ajout de son refusé");
        Session.connecter("simple", Role.UTILISATEUR);
        verifier(erreurDroits(() -> sons.ajouterSon(essai)), "utilisateur : ajout de son refusé");
        verifier(erreurDroits(() -> sons.definirSonDeLaMosquee("adhan.wav")), "utilisateur : choix du son de la mosquée refusé");
        Session.deconnecter();
        Session.connecter("chef", Role.ADMIN);

        File bon = creerWav(temp.resolve("matin.wav"));
        File bon2 = creerWav(temp.resolve("ancien.wav"));
        verifier("matin.wav".equals(sons.ajouterSon(bon)), "un vrai WAV est ajouté");
        sons.ajouterSon(bon2);
        verifier(sons.sonsDisponibles().equals(List.of("adhan.wav", "ancien.wav", "matin.wav")),
                "les sons sont listés : défaut d'abord, puis par ordre alphabétique");

        File faux = temp.resolve("faux.wav").toFile();
        Files.writeString(faux.toPath(), "ceci n'est pas un fichier audio");
        verifier(erreurAuth(() -> sons.ajouterSon(faux), "son.erreur_illisible"),
                "un faux .wav (autre format renommé) est refusé");
        verifier(!Files.exists(dossier.resolve("faux.wav")), "le faux .wav n'est pas copié");

        File mp3 = temp.resolve("voix.mp3").toFile();
        Files.writeString(mp3.toPath(), "x");
        verifier(erreurAuth(() -> sons.ajouterSon(mp3), "son.erreur_format"), "un fichier .mp3 est refusé");

        File memeNom = creerWav(temp.resolve("autre").resolve("adhan.wav"));
        verifier(erreurAuth(() -> sons.ajouterSon(memeNom), "son.erreur_nom"),
                "un son ne peut pas remplacer celui de l'application");

        boolean refuse = false;
        try {
            sons.ouvrir("../secret.wav");
        } catch (IOException e) {
            refuse = true;
        }
        verifier(refuse, "un nom avec un chemin (../secret.wav) est refusé");

        // Son de la mosquée : joué pour les visiteurs
        sons.definirSonDeLaMosquee("ancien.wav");
        verifier("ancien.wav".equals(sons.sonDeLaMosquee()), "l'admin choisit le son de la mosquée");
        Session.deconnecter();
        verifier("ancien.wav".equals(sons.sonEffectif()), "visiteur : son choisi pour la mosquée");
        Session.connecter("chef", Role.ADMIN);
        sons.supprimerSon("ancien.wav");
        verifier("adhan.wav".equals(sons.sonDeLaMosquee()), "son de la mosquée supprimé : retour au son par défaut");
        Session.deconnecter();
        verifier("adhan.wav".equals(sons.sonEffectif()), "visiteur : son par défaut");
        prefs.enregistrerSon("ali", "matin.wav");
        Session.connecter("ali", Role.UTILISATEUR);
        verifier("matin.wav".equals(sons.sonEffectif()), "compte connecté : son qu'il a choisi");
        Session.deconnecter();
        Session.connecter("chef", Role.ADMIN);
        sons.supprimerSon("matin.wav");
        Session.deconnecter();
        Session.connecter("ali", Role.UTILISATEUR);
        verifier("adhan.wav".equals(sons.sonEffectif()), "son choisi supprimé : retour au son par défaut");
        Session.deconnecter();
    }

    // Vrai si l'action est refusée parce que l'utilisateur n'est pas administrateur
    private static boolean erreurDroits(ThrowingRunnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalStateException e) {
            return "auth.erreur_droits".equals(e.getMessage());
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- Textes ----------

    private static void testTextes() {
        verifier(TextesUtilisateur.cles(Langue.FR).equals(TextesUtilisateur.cles(Langue.EN))
                && TextesUtilisateur.cles(Langue.FR).equals(TextesUtilisateur.cles(Langue.AR)),
                "les trois langues ont exactement les mêmes " + TextesUtilisateur.cles(Langue.FR).size() + " textes");
        I18n.changerLangue(Langue.FR);
        verifier(TextesUtilisateur.t("cle.inconnue").equals("!cle.inconnue!"), "texte manquant : bien visible");
        verifier(TextesUtilisateur.t("auth.erreur_bloque", 12).contains("12"), "les valeurs {0} sont remplacées");
    }

    // ---------- Connexion et inscription ----------

    private static void testPanneauConnexion() {
        Session.deconnecter();
        I18n.changerLangue(Langue.FR);
        AuthService auth = new AuthService(new MemoireUtilisateurs(), 1000, 5, 1000);
        boolean[] ferme = {false};

        AuthPanel p = new AuthPanel(auth, () -> ferme[0] = true);
        List<JPasswordField> mdps = tous(p, JPasswordField.class);
        verifier(mdps.get(1).isVisible(), "aucun compte : on commence par l'inscription (confirmation visible)");
        verifier(contientTexte(p, "Premier compte : il sera administrateur"), "le premier compte est annoncé comme administrateur");
        verifier(!tous(p, javax.swing.JButton.class).get(0).isVisible(), "aucun compte : pas de lien vers la connexion");

        remplir(p, "sara", "secret1", "secret1");
        premierBouton(p).doClick();
        verifier(Session.estAdmin() && "sara".equals(Session.getNom()) && ferme[0],
                "l'inscription connecte directement, en administrateur, et ferme la fenêtre");
        Session.deconnecter();

        ferme[0] = false;
        AuthPanel p2 = new AuthPanel(auth, () -> ferme[0] = true);
        verifier(!tous(p2, JPasswordField.class).get(1).isVisible(), "des comptes existent : on commence par la connexion");
        remplir(p2, "sara", "faux", "");
        premierBouton(p2).doClick();
        verifier(contientTexte(p2, "Identifiant ou mot de passe incorrect") && !Session.estConnecte() && !ferme[0],
                "mauvais mot de passe : message d'erreur, fenêtre ouverte");
        remplir(p2, "sara", "secret1", "");
        premierBouton(p2).doClick();
        verifier(Session.estAdmin() && ferme[0], "bon mot de passe : connecté");
        Session.deconnecter();

        AuthPanel p3 = new AuthPanel(auth, () -> { });
        tous(p3, javax.swing.JButton.class).get(0).doClick();               // « Créer un compte »
        verifier(tous(p3, JPasswordField.class).get(1).isVisible(), "le lien ouvre l'inscription");
        remplir(p3, "ali", "motdepasse", "motdepasse");
        premierBouton(p3).doClick();
        verifier(Session.getRole() == Role.UTILISATEUR && "ali".equals(Session.getNom()),
                "le deuxième compte inscrit est un simple utilisateur");
        Session.deconnecter();

        I18n.changerLangue(Langue.AR);
        AuthPanel p4 = new AuthPanel(auth, () -> { });
        verifier(contientTexte(p4, "تسجيل الدخول") && !p4.getComponentOrientation().isLeftToRight(),
                "connexion en arabe, de droite à gauche");
        I18n.changerLangue(Langue.FR);
    }

    // ---------- Icônes et menu ----------

    private static void testBarreEtMenu() {
        Session.deconnecter();
        I18n.changerLangue(Langue.FR);
        MemoireUtilisateurs depot = new MemoireUtilisateurs();
        AuthService auth = new AuthService(depot, 1000, 5, 1000);
        auth.inscrire("sara", "secret1", "secret1");
        auth.inscrire("ali", "motdepasse", "motdepasse");

        BarreUtilisateur barre = BarreUtilisateur.construire(new JPanel(), new JPanel(), auth,
                new MosqueeService(new MosqueeRepositoryMemoire()), null, null);

        verifier(!barre.menuEstVisible(), "visiteur : l'icône de menu est cachée");
        verifier("Connexion".equals(barre.infoBulleCompte()), "visiteur : l'icône de compte propose la connexion");

        auth.connecter("ali", "motdepasse");
        verifier(barre.menuEstVisible() && "ali".equals(barre.infoBulleCompte()),
                "connecté : l'icône de menu apparaît et le compte affiche son nom");
        List<String> menuUtilisateur = elements(barre.construireMenu());
        verifier(menuUtilisateur.equals(List.of("Tous les versets", "Mosquées", "Langue", "Son de l'adhan",
                "Fond d'écran", "Mon compte", "Se déconnecter")),
                "menu d'un utilisateur : " + menuUtilisateur);

        auth.deconnecter();
        verifier(!barre.menuEstVisible(), "déconnecté : l'icône de menu disparaît");

        auth.connecter("sara", "secret1");
        List<String> menuAdmin = elements(barre.construireMenu());
        verifier(menuAdmin.size() == 9 && menuAdmin.contains("Temps d'attente (iqama)")
                && menuAdmin.contains("Gérer les comptes"),
                "menu de l'administrateur : en plus, le temps d'attente et les comptes");
        verifier(!menuUtilisateur.contains("Gérer les comptes"), "l'utilisateur n'a pas la gestion des comptes");

        I18n.changerLangue(Langue.EN);
        verifier(elements(barre.construireMenu()).contains("All verses"), "menu en anglais");
        I18n.changerLangue(Langue.AR);
        JPopupMenu arabe = barre.construireMenu();
        verifier(elements(arabe).contains("جميع الآيات") && !arabe.getComponentOrientation().isLeftToRight(),
                "menu en arabe, de droite à gauche");
        I18n.changerLangue(Langue.FR);
        auth.deconnecter();
    }

    // ---------- Mosquées ----------

    private static void testMosquees() {
        I18n.changerLangue(Langue.FR);
        MosqueeService service = new MosqueeService(new MosqueeRepositoryMemoire());
        int[] appels = {0};

        Session.deconnecter();
        Session.connecter("ali", Role.UTILISATEUR);
        MosqueesPanel p = new MosqueesPanel(service, () -> appels[0]++);
        verifier(p.nombreDeMosquees() == 2, "la liste montre les 2 mosquées");
        verifier(!tous(p, JToggleButton.class).get(0).isVisible(),
                "un utilisateur ne peut pas changer la mosquée affichée");

        Session.deconnecter();
        Session.connecter("sara", Role.ADMIN);
        MosqueesPanel admin = new MosqueesPanel(service, () -> appels[0]++);
        verifier(tous(admin, JToggleButton.class).get(0).isVisible(), "l'administrateur voit le bouton « Afficher »");
        tous(admin, JList.class).get(0).setSelectedIndex(1);
        tous(admin, JToggleButton.class).get(0).doClick();
        verifier("Mosquée B".equals(service.nomMosqueeActive()) && appels[0] == 1,
                "l'administrateur change la mosquée affichée et l'écran est prévenu");
        Session.deconnecter();
    }

    // ---------- Son ----------

    private static void testPanneauSon(Path temp) throws Exception {
        I18n.changerLangue(Langue.FR);
        Path dossier = temp.resolve("sons-ecran");
        PreferencesService prefs = new PreferencesService(new MemoireRepository());
        SonService sons = new SonService(dossier, prefs);
        sons.ajouterSon(creerWav(temp.resolve("soir.wav")));

        Session.deconnecter();
        Session.connecter("ali", Role.UTILISATEUR);
        SonPanel panneau = new SonPanel(sons, prefs, new SonAdhan(sons));

        JComboBox<?> combo = premier(panneau, JComboBox.class);
        verifier(combo.getItemCount() == 2 && "adhan.wav".equals(combo.getSelectedItem()),
                "la liste propose le son par défaut et « soir », le défaut étant choisi");

        combo.setSelectedItem("soir.wav");
        verifier("soir.wav".equals(prefs.sonDe("ali")), "choisir un son l'enregistre dans le compte");

        Session.deconnecter();
        Session.connecter("fatima", Role.UTILISATEUR);
        panneau.rafraichir();
        verifier("adhan.wav".equals(combo.getSelectedItem()), "un autre compte voit le son par défaut");
        Session.deconnecter();
        Session.connecter("ali", Role.UTILISATEUR);
        panneau.rafraichir();
        verifier("soir.wav".equals(combo.getSelectedItem()), "le même compte retrouve son son");
        Session.deconnecter();

        verifier(contientTexte(panneau, "Son de l'adhan") && contientTexte(panneau, "Écouter"), "textes en français");
        I18n.changerLangue(Langue.EN);
        SonPanel en = new SonPanel(sons, prefs, new SonAdhan(sons));
        verifier(contientTexte(en, "Adhan sound") && contientTexte(en, "Play"), "textes en anglais");
        I18n.changerLangue(Langue.AR);
        SonPanel ar = new SonPanel(sons, prefs, new SonAdhan(sons));
        verifier(contientTexte(ar, "صوت الأذان") && contientTexte(ar, "استماع")
                && !ar.getComponentOrientation().isLeftToRight(), "textes en arabe, de droite à gauche");
        I18n.changerLangue(Langue.FR);
    }

    // ---------- Page « Tous les versets » ----------

    private static void testPageVersets() {
        List<Verset> versets = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            versets.add(new Verset(i, 1, "نص الآية رقم " + i, "سورة : " + i));
        }
        I18n.changerLangue(Langue.FR);
        TousLesVersetsPanel page = new TousLesVersetsPanel(versets, null);
        verifier(page.nombreDeVersets() == 12, "la page contient les 12 versets");
        verifier(contientTexte(page, "Tous les versets (12)"), "le titre indique le nombre de versets");
        I18n.changerLangue(Langue.EN);
        verifier(contientTexte(page, "All verses (12)"), "titre en anglais");
        I18n.changerLangue(Langue.AR);
        verifier(contientTexte(page, "جميع الآيات (12)"), "titre en arabe");
        I18n.changerLangue(Langue.FR);
    }

    // ---------- Outils ----------

    private static void verifier(boolean ok, String message) {
        System.out.println((ok ? "OK     " : "ECHEC  ") + message);
        if (ok) {
            reussis++;
        } else {
            echecs++;
        }
    }

    private static boolean refuse(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    // Vrai si l'action échoue avec exactement ce message (clé de traduction)
    private static boolean erreurAuth(ThrowingRunnable action, String message) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException e) {
            return message.equals(e.getMessage());
        } catch (Exception e) {
            return false;
        }
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static File creerWav(Path chemin) throws Exception {
        Files.createDirectories(chemin.getParent());
        AudioFormat format = new AudioFormat(8000f, 8, 1, true, false);
        AudioInputStream audio = new AudioInputStream(new ByteArrayInputStream(new byte[8000]), format, 8000);
        AudioSystem.write(audio, AudioFileFormat.Type.WAVE, chemin.toFile());
        return chemin.toFile();
    }

    private static <T extends Component> List<T> tous(Container racine, Class<T> type) {
        List<T> resultat = new ArrayList<>();
        collecter(racine, type, resultat);
        return resultat;
    }

    private static <T extends Component> void collecter(Container racine, Class<T> type, List<T> sortie) {
        for (Component c : racine.getComponents()) {
            if (type.isInstance(c)) {
                sortie.add(type.cast(c));
            }
            if (c instanceof Container) {
                collecter((Container) c, type, sortie);
            }
        }
    }

    private static <T extends Component> T premier(Container racine, Class<T> type) {
        return tous(racine, type).get(0);
    }

    private static AbstractButton premierBouton(Container racine) {
        return premier(racine, JToggleButton.class);
    }

    // Remplit l'identifiant et les deux champs de mot de passe
    private static void remplir(Container panneau, String login, String mdp, String confirmation) {
        for (JTextField champ : tous(panneau, JTextField.class)) {
            if (!(champ instanceof JPasswordField)) {
                champ.setText(login);
                break;
            }
        }
        List<JPasswordField> mdps = tous(panneau, JPasswordField.class);
        mdps.get(0).setText(mdp);
        mdps.get(1).setText(confirmation);
    }

    private static boolean contientTexte(Container racine, String texte) {
        for (Component c : racine.getComponents()) {
            if (c instanceof JLabel && texte.equals(((JLabel) c).getText())) {
                return true;
            }
            if (c instanceof AbstractButton && texte.equals(((AbstractButton) c).getText())) {
                return true;
            }
            if (c instanceof Container && contientTexte((Container) c, texte)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> elements(JPopupMenu menu) {
        List<String> noms = new ArrayList<>();
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenuItem) {
                noms.add(((JMenuItem) c).getText());
            }
        }
        return noms;
    }

    private static void supprimer(Path dossier) {
        try (var flux = Files.walk(dossier)) {
            flux.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException e) {
            // dossier temporaire : sans importance
        }
    }

    // ---------- Fausses sources de données (rien n'est écrit sur le disque) ----------

    private static class MemoireRepository extends PreferencesRepository {

        private Map<String, PreferencesUtilisateur> contenu = new HashMap<>();

        @Override
        public Map<String, PreferencesUtilisateur> charger() {
            return copie(contenu);
        }

        @Override
        public void enregistrer(Map<String, PreferencesUtilisateur> preferences) {
            contenu = copie(preferences);
        }

        private static Map<String, PreferencesUtilisateur> copie(Map<String, PreferencesUtilisateur> source) {
            Map<String, PreferencesUtilisateur> resultat = new HashMap<>();
            source.forEach((compte, p) -> {
                PreferencesUtilisateur c = new PreferencesUtilisateur();
                c.setLangue(p.getLangue());
                c.setFond(p.getFond());
                c.setSon(p.getSon());
                resultat.put(compte, c);
            });
            return resultat;
        }
    }

    private static class MemoireUtilisateurs extends UtilisateurRepository {

        private final List<Utilisateur> contenu = new ArrayList<>();

        @Override
        public List<Utilisateur> charger() {
            List<Utilisateur> copie = new ArrayList<>();
            contenu.forEach(u -> copie.add(u.copie()));
            return copie;
        }

        @Override
        public void enregistrer(List<Utilisateur> utilisateurs) {
            contenu.clear();
            utilisateurs.forEach(u -> contenu.add(u.copie()));
        }

        String texteBrut() {
            StringBuilder sb = new StringBuilder();
            contenu.forEach(u -> sb.append(u.getLogin()).append(u.getSel()).append(u.getHash())
                    .append(u.getRole()).append(u.isActif()));
            return sb.toString();
        }
    }

    private static class MosqueeRepositoryMemoire extends MosqueeRepository {

        private final List<Mosquee> contenu = new ArrayList<>();

        MosqueeRepositoryMemoire() {
            contenu.add(mosquee("Mosquée A", true));
            contenu.add(mosquee("Mosquée B", false));
        }

        private static Mosquee mosquee(String nom, boolean active) {
            Mosquee m = new Mosquee();
            m.setNom(nom);
            m.setVille("Fès");
            m.setActive(active);
            return m;
        }

        @Override
        public List<Mosquee> trouverToutes() {
            return new ArrayList<>(contenu);
        }

        @Override
        public void enregistrer(List<Mosquee> mosquees) {
            // en mémoire : rien à écrire
        }
    }
}
