package com.mosquetime.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import com.mosquetime.model.Role;
import com.mosquetime.model.Utilisateur;
import com.mosquetime.repository.UtilisateurRepository;
import com.mosquetime.util.Session;

/**
 * Comptes : inscription, connexion, mot de passe et gestion par l'administrateur.
 *
 * Règles de sécurité :
 *  - mots de passe enregistrés sous forme d'empreinte PBKDF2 avec un sel propre à chaque compte ;
 *  - l'inscription ne choisit jamais le rôle : le tout premier compte est ADMIN, les suivants
 *    sont UTILISATEUR ;
 *  - un utilisateur ne peut jamais changer son rôle ; seul un administrateur change celui
 *    des AUTRES comptes (vérifié ici, pas seulement dans l'écran) ;
 *  - blocage temporaire après plusieurs échecs de connexion ;
 *  - message identique pour « identifiant inconnu » et « mot de passe faux ».
 *
 * Les messages des erreurs sont des clés de traduction (AuthException.getCle()).
 */
public class AuthService {

    private static final int ITERATIONS = 120_000;
    private static final int LONGUEUR_CLE = 256;
    private static final int LONGUEUR_SEL = 16;
    private static final int MAX_ECHECS = 5;
    private static final long BLOCAGE_MS = 30_000;
    private static final int MDP_MIN = 6;
    private static final int MDP_MAX = 100;
    private static final Pattern LOGIN = Pattern.compile("^[\\p{L}\\p{N}._-]{3,20}$");

    private final UtilisateurRepository repository;
    private final int iterations;
    private final int maxEchecs;
    private final long blocageMs;
    private final SecureRandom hasard = new SecureRandom();

    private final List<Utilisateur> comptes;
    private final Map<String, Echecs> echecs = new HashMap<>();

    private static class Echecs {
        int nombre;
        long bloqueJusqua;
    }

    public AuthService() {
        this(new UtilisateurRepository(), ITERATIONS, MAX_ECHECS, BLOCAGE_MS);
    }

    // Réglages choisis (utile pour les tests : moins d'itérations, blocage court)
    public AuthService(UtilisateurRepository repository, int iterations, int maxEchecs, long blocageMs) {
        this.repository = repository;
        this.iterations = iterations;
        this.maxEchecs = maxEchecs;
        this.blocageMs = blocageMs;
        this.comptes = new ArrayList<>(repository.charger());
    }

    // ---------- Inscription et connexion ----------

    public synchronized boolean aucunCompte() {
        return comptes.isEmpty();
    }

    /** Crée un compte et renvoie son rôle (ADMIN pour le tout premier, sinon UTILISATEUR). */
    public synchronized Role inscrire(String login, String motDePasse, String confirmation) {
        String nom = nettoyer(login);
        if (!LOGIN.matcher(nom).matches()) {
            throw new AuthException("auth.erreur_login");
        }
        verifierMotDePasse(motDePasse);
        if (!motDePasse.equals(confirmation)) {
            throw new AuthException("auth.erreur_mdp_diff");
        }
        if (trouver(nom) != null) {
            throw new AuthException("auth.erreur_existe");
        }

        Utilisateur compte = new Utilisateur();
        compte.setLogin(nom);
        definirMotDePasse(compte, motDePasse);
        compte.setRole(comptes.isEmpty() ? Role.ADMIN : Role.UTILISATEUR);
        compte.setActif(true);

        comptes.add(compte);
        sauvegarder();
        return compte.getRole();
    }

    /** Vérifie l'identifiant et le mot de passe, puis ouvre la session. */
    public synchronized void connecter(String login, String motDePasse) {
        String nom = nettoyer(login);
        String cle = nom.toLowerCase(Locale.ROOT);

        verifierBlocage(cle);

        Utilisateur compte = trouver(nom);
        boolean valide = verifier(compte, motDePasse);
        if (compte == null || !valide) {
            enregistrerEchec(cle);
            throw new AuthException("auth.erreur_identifiants");
        }
        if (!compte.isActif()) {
            throw new AuthException("auth.erreur_desactive");
        }

        echecs.remove(cle);
        Session.connecter(compte.getLogin(), compte.getRole());
    }

    public void deconnecter() {
        Session.deconnecter();
    }

    // ---------- Mon compte ----------

    /** Change le mot de passe du compte connecté (jamais celui d'un autre). */
    public synchronized void changerMotDePasse(String ancien, String nouveau, String confirmation) {
        Utilisateur compte = compteConnecte();
        String cle = compte.getLogin().toLowerCase(Locale.ROOT);
        verifierBlocage(cle);

        if (!verifier(compte, ancien)) {
            enregistrerEchec(cle);
            throw new AuthException("compte.erreur_ancien");
        }
        verifierMotDePasse(nouveau);
        if (!nouveau.equals(confirmation)) {
            throw new AuthException("auth.erreur_mdp_diff");
        }

        echecs.remove(cle);
        definirMotDePasse(compte, nouveau);
        sauvegarder();
    }

    // ---------- Gestion des comptes (administrateur) ----------

    public synchronized List<Utilisateur> lister() {
        exigerAdmin();
        List<Utilisateur> copie = new ArrayList<>();
        for (Utilisateur u : comptes) {
            copie.add(u.copie());
        }
        return copie;
    }

    /** Change le rôle d'un AUTRE compte (jamais vers ADMIN : il n'y a qu'un administrateur). */
    public synchronized void changerRole(String login, Role nouveauRole) {
        exigerAdmin();
        if (nouveauRole == null || nouveauRole == Role.VISITEUR) {
            throw new AuthException("auth.erreur_droits");
        }
        Utilisateur cible = cibleAutreQueSoi(login);
        // Un seul administrateur : le premier compte créé. On n'en promeut pas un autre.
        if (nouveauRole == Role.ADMIN) {
            throw new AuthException("auth.erreur_un_seul_admin");
        }
        cible.setRole(nouveauRole);
        sauvegarder();
    }

    /** Active ou désactive un AUTRE compte. */
    public synchronized void changerActif(String login, boolean actif) {
        exigerAdmin();
        Utilisateur cible = cibleAutreQueSoi(login);
        cible.setActif(actif);
        sauvegarder();
    }

    // ---------- Contrôles ----------

    private void exigerAdmin() {
        if (!Session.estAdmin()) {
            throw new AuthException("auth.erreur_droits");
        }
    }

    private Utilisateur compteConnecte() {
        if (!Session.estConnecte()) {
            throw new AuthException("auth.erreur_connexion");
        }
        Utilisateur compte = trouver(Session.getNom());
        if (compte == null) {
            throw new AuthException("auth.erreur_introuvable");
        }
        return compte;
    }

    private Utilisateur cibleAutreQueSoi(String login) {
        Utilisateur cible = trouver(nettoyer(login));
        if (cible == null) {
            throw new AuthException("auth.erreur_introuvable");
        }
        if (cible.getLogin().equalsIgnoreCase(Session.getNom())) {
            throw new AuthException("auth.erreur_soi");
        }
        return cible;
    }

    private void verifierMotDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < MDP_MIN || motDePasse.length() > MDP_MAX) {
            throw new AuthException("auth.erreur_mdp_court");
        }
    }

    private void verifierBlocage(String cle) {
        Echecs e = echecs.get(cle);
        long maintenant = System.currentTimeMillis();
        if (e != null && maintenant < e.bloqueJusqua) {
            long secondes = Math.max(1, (e.bloqueJusqua - maintenant + 999) / 1000);
            throw new AuthException("auth.erreur_bloque", secondes);
        }
    }

    private void enregistrerEchec(String cle) {
        Echecs e = echecs.computeIfAbsent(cle, k -> new Echecs());
        e.nombre++;
        if (e.nombre >= maxEchecs) {
            e.nombre = 0;
            e.bloqueJusqua = System.currentTimeMillis() + blocageMs;
        }
    }

    // ---------- Mots de passe ----------

    private void definirMotDePasse(Utilisateur compte, String motDePasse) {
        byte[] sel = new byte[LONGUEUR_SEL];
        hasard.nextBytes(sel);
        compte.setSel(Base64.getEncoder().encodeToString(sel));
        compte.setIterations(iterations);
        compte.setHash(Base64.getEncoder().encodeToString(hacher(motDePasse, sel, iterations)));
    }

    // Compare en temps constant. Si le compte n'existe pas, on fait quand même le calcul :
    // le temps de réponse ne révèle pas si l'identifiant existe.
    private boolean verifier(Utilisateur compte, String motDePasse) {
        if (motDePasse == null) {
            motDePasse = "";
        }
        if (compte == null || compte.getSel() == null || compte.getHash() == null) {
            hacher(motDePasse, new byte[LONGUEUR_SEL], iterations);
            return false;
        }
        byte[] attendu = Base64.getDecoder().decode(compte.getHash());
        byte[] calcule = hacher(motDePasse, Base64.getDecoder().decode(compte.getSel()),
                compte.getIterations() > 0 ? compte.getIterations() : iterations);
        return MessageDigest.isEqual(attendu, calcule);
    }

    private static byte[] hacher(String motDePasse, byte[] sel, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), sel, iterations, LONGUEUR_CLE);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Calcul de l'empreinte impossible", e);
        } finally {
            spec.clearPassword();
        }
    }

    // ---------- Données ----------

    private Utilisateur trouver(String login) {
        if (login == null) {
            return null;
        }
        for (Utilisateur u : comptes) {
            if (u.getLogin() != null && u.getLogin().equalsIgnoreCase(login)) {
                return u;
            }
        }
        return null;
    }

    private void sauvegarder() {
        try {
            repository.enregistrer(comptes);
        } catch (RuntimeException e) {
            throw new AuthException("auth.erreur_ecriture");
        }
    }

    private static String nettoyer(String texte) {
        return texte == null ? "" : texte.trim();
    }
}
