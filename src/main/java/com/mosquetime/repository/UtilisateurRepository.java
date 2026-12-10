package com.mosquetime.repository;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.reflect.TypeToken;
import com.mosquetime.model.Utilisateur;

/** utilisateurs.json : la liste des comptes (avec les empreintes des mots de passe). */
public class UtilisateurRepository {

    private static final String FICHIER = "utilisateurs.json";
    private static final TypeToken<List<Utilisateur>> TYPE = new TypeToken<List<Utilisateur>>() {};

    /**
     * Fichier vide : aucun compte. Fichier illisible : on s'arrête avec une erreur, au lieu de
     * repartir « sans compte », ce qui permettrait à n'importe qui de se déclarer administrateur.
     */
    public List<Utilisateur> charger() {
        try {
            List<Utilisateur> lus = JsonManager.lire(FICHIER, TYPE);
            return (lus != null) ? new ArrayList<>(lus) : new ArrayList<>();
        } catch (RuntimeException e) {
            throw new IllegalStateException("utilisateurs.json illisible : " + e.getMessage(), e);
        }
    }

    public void enregistrer(List<Utilisateur> utilisateurs) {
        JsonManager.ecrire(FICHIER, utilisateurs);
    }
}
