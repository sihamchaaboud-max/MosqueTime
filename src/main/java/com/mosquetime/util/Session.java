package com.mosquetime.util;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.mosquetime.model.Role;

/**
 * Qui est connecté à l'application. Sans connexion, le rôle est VISITEUR.
 *
 * CONTRAT PARTAGÉ : seul le service d'authentification (AuthService) doit appeler
 * connecter(), après avoir vérifié le mot de passe. Les écrans, eux, ne font que lire
 * (estConnecte(), estAdmin()) et s'abonner aux changements.
 */
public final class Session {

    private static Role role = Role.VISITEUR;
    private static String nom = null;
    private static final List<Runnable> ECOUTEURS = new CopyOnWriteArrayList<>();

    private Session() {
    }

    // Appelé après une connexion réussie. Le rôle vient du compte, jamais d'un champ de l'écran.
    public static synchronized void connecter(String nomCompte, Role roleCompte) {
        if (nomCompte == null || nomCompte.isBlank()) {
            throw new IllegalArgumentException("Nom de compte vide");
        }
        if (roleCompte == null || roleCompte == Role.VISITEUR) {
            throw new IllegalArgumentException("Un compte connecté est UTILISATEUR ou ADMIN");
        }
        nom = nomCompte.trim();
        role = roleCompte;
        prevenir();
    }

    public static synchronized void deconnecter() {
        nom = null;
        role = Role.VISITEUR;
        prevenir();
    }

    public static synchronized Role getRole() {
        return role;
    }

    // Nom du compte connecté, ou null pour un visiteur
    public static synchronized String getNom() {
        return nom;
    }

    public static synchronized boolean estConnecte() {
        return role != Role.VISITEUR;
    }

    public static synchronized boolean estAdmin() {
        return role == Role.ADMIN;
    }

    // Appelé à chaque connexion et déconnexion (pour afficher ou cacher des éléments)
    public static void ajouterEcouteur(Runnable ecouteur) {
        ECOUTEURS.add(ecouteur);
    }

    private static void prevenir() {
        for (Runnable ecouteur : ECOUTEURS) {
            ecouteur.run();
        }
    }
}
