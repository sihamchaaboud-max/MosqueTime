package com.mosquetime.model;

/**
 * Rôles de l'application.
 *  - VISITEUR     : personne n'est connecté (c'est l'état par défaut de l'écran)
 *  - UTILISATEUR  : compte connecté, sans droit d'administration
 *  - ADMIN        : compte connecté qui gère le contenu et les comptes
 *
 * Un utilisateur ne peut jamais changer son propre rôle : seul l'administrateur le fait,
 * et la vérification est dans le service des comptes (pas seulement dans l'écran).
 */
public enum Role {
    VISITEUR,
    UTILISATEUR,
    ADMIN
}
