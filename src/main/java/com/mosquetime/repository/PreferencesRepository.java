package com.mosquetime.repository;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.reflect.TypeToken;
import com.mosquetime.model.PreferencesUtilisateur;

/** preferences.json : les choix de chaque compte, rangés par nom de compte. */
public class PreferencesRepository {

    private static final String FICHIER = "preferences.json";
    private static final TypeToken<Map<String, PreferencesUtilisateur>> TYPE =
            new TypeToken<Map<String, PreferencesUtilisateur>>() {};

    // Fichier absent, vide ou illisible : aucune préférence
    public Map<String, PreferencesUtilisateur> charger() {
        try {
            Map<String, PreferencesUtilisateur> lues = JsonManager.lire(FICHIER, TYPE);
            return (lues != null) ? new HashMap<>(lues) : new HashMap<>();
        } catch (RuntimeException e) {
            System.err.println("preferences.json illisible : " + e.getMessage());
            return new HashMap<>();
        }
    }

    public void enregistrer(Map<String, PreferencesUtilisateur> preferences) {
        JsonManager.ecrire(FICHIER, preferences);
    }
}
