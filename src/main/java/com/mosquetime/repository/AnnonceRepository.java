package com.mosquetime.repository;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.reflect.TypeToken;
import com.mosquetime.model.Annonce;

public class AnnonceRepository {

    private static final String FICHIER = "annonces.json";

    private List<Annonce> annonces;

    public AnnonceRepository() {
        Type type = new TypeToken<List<Annonce>>() {}.getType();
        List<Annonce> lues = JsonManager.lire(FICHIER, type);
        annonces = (lues == null) ? new ArrayList<>() : lues;
    }

    public List<Annonce> getTous() {
        return annonces;
    }

    // Écrit la liste actuelle dans le fichier data/annonces.json
    public void enregistrer() {
        JsonManager.ecrire(FICHIER, annonces);
    }
}
