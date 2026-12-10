package com.mosquetime.repository;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.reflect.TypeToken;
import com.mosquetime.model.Theme;

public class ThemeRepository {

    private static final String FICHIER = "themes.json";

    private List<Theme> themes;

    public ThemeRepository() {
        Type type = new TypeToken<List<Theme>>() {}.getType();
        List<Theme> lus = JsonManager.lire(FICHIER, type);
        themes = (lus == null) ? new ArrayList<>() : lus;
    }

    // Récupérer tous les thèmes
    public List<Theme> getTous() {
        return themes;
    }

    // Récupérer un thème par son identifiant (null si inconnu)
    public Theme getParId(int id) {
        return themes.stream()
                .filter(t -> t.getId() == id)
                .findFirst()
                .orElse(null);
    }

    // Écrit la liste actuelle dans le fichier data/themes.json
    public void enregistrer() {
        JsonManager.ecrire(FICHIER, themes);
    }
}
