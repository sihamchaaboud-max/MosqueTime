package com.mosquetime.service;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.mosquetime.model.Langue;
import com.mosquetime.model.PreferencesUtilisateur;
import com.mosquetime.repository.PreferencesRepository;
import com.mosquetime.util.I18n;
import com.mosquetime.util.Session;

/**
 * Mémorise les choix de chaque compte (langue, fond, son de l'adhan).
 * Deux comptes sur le même ordinateur ne partagent pas leurs choix.
 *
 * Après demarrer() :
 *  - quand un compte se connecte, sa langue (et son fond) sont appliqués ;
 *  - quand il change la langue, elle est enregistrée dans son compte.
 */
public class PreferencesService {

    private static PreferencesService partage;

    private final PreferencesRepository repository;
    private final Map<String, PreferencesUtilisateur> preferences;

    private Consumer<String> applicateurFond;    // appliqué par l'interface (fournit le fond)
    private boolean demarre = false;

    public PreferencesService() {
        this(new PreferencesRepository());
    }

    public PreferencesService(PreferencesRepository repository) {
        this.repository = repository;
        this.preferences = new HashMap<>(repository.charger());
    }

    // Instance commune à toute l'application (même mémoire pour tous les écrans)
    public static synchronized PreferencesService partage() {
        if (partage == null) {
            partage = new PreferencesService();
        }
        return partage;
    }

    // ---------- Lecture ----------

    public synchronized Langue langueDe(String compte) {
        PreferencesUtilisateur p = preferences.get(compte);
        return (p == null) ? null : p.getLangue();
    }

    public synchronized String fondDe(String compte) {
        PreferencesUtilisateur p = preferences.get(compte);
        return (p == null) ? null : p.getFond();
    }

    public synchronized String sonDe(String compte) {
        PreferencesUtilisateur p = preferences.get(compte);
        return (p == null) ? null : p.getSon();
    }

    // ---------- Écriture ----------

    public synchronized void enregistrerLangue(String compte, Langue langue) {
        entree(compte).setLangue(langue);
        repository.enregistrer(preferences);
    }

    public synchronized void enregistrerFond(String compte, String fond) {
        entree(compte).setFond(fond);
        repository.enregistrer(preferences);
    }

    public synchronized void enregistrerSon(String compte, String son) {
        entree(compte).setSon(son);
        repository.enregistrer(preferences);
    }

    private PreferencesUtilisateur entree(String compte) {
        if (compte == null || compte.isBlank()) {
            throw new IllegalArgumentException("Aucun compte connecté");
        }
        return preferences.computeIfAbsent(compte, c -> new PreferencesUtilisateur());
    }

    // ---------- Suivi de la connexion ----------

    // L'interface indique comment appliquer un fond (ex. choisir l'image puis rafraîchir l'écran)
    public synchronized void setApplicateurFond(Consumer<String> applicateurFond) {
        this.applicateurFond = applicateurFond;
    }

    // À appeler une fois au démarrage de l'application (Main)
    public synchronized void demarrer() {
        if (demarre) {
            return;
        }
        demarre = true;

        // À la connexion : on applique les choix du compte
        Session.ajouterEcouteur(() -> {
            if (Session.estConnecte()) {
                appliquerPourCompte(Session.getNom());
            }
        });

        // Quand un compte connecté change la langue, elle est retenue dans son compte
        I18n.ajouterEcouteur(() -> {
            if (Session.estConnecte()) {
                try {
                    enregistrerLangue(Session.getNom(), I18n.getLangue());
                } catch (RuntimeException e) {
                    System.err.println("Langue non retenue : " + e.getMessage());
                }
            }
        });
    }

    private void appliquerPourCompte(String compte) {
        Langue langue = langueDe(compte);
        if (langue != null) {
            I18n.changerLangue(langue);
        }
        String fond = fondDe(compte);
        Consumer<String> applicateur;
        synchronized (this) {
            applicateur = applicateurFond;
        }
        if (fond != null && applicateur != null) {
            applicateur.accept(fond);
        }
    }
}
