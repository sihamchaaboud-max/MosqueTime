package com.mosquetime.repository;

import com.google.gson.reflect.TypeToken;
import com.mosquetime.model.Horaire;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class HoraireRepository {

    private static final String FICHIER = "horaires.json";

    public List<Horaire> trouverTous() {
        List<Horaire> liste = JsonManager.lire(FICHIER, new TypeToken<List<Horaire>>() {});
        if (liste == null) {
            return new ArrayList<>();
        }
        return liste;
    }

    public Optional<Horaire> trouverParDate(LocalDate date) {
        for (Horaire h : trouverTous()) {
            if (date.equals(h.getDate())) {
                return Optional.of(h);
            }
        }
        return Optional.empty();
    }

    public void enregistrer(Horaire horaire) {
        List<Horaire> liste = trouverTous();
        boolean remplace = false;

        for (int i = 0; i < liste.size(); i++) {
            if (liste.get(i).getDate().equals(horaire.getDate())) {
                liste.set(i, horaire);
                remplace = true;
                break;
            }
        }
        if (!remplace) {
            liste.add(horaire);
        }
        JsonManager.ecrire(FICHIER, liste);
    }

    // Enregistre plusieurs jours d'un coup (un seul fichier écrit). Un jour déjà présent est remplacé.
    public void enregistrerTous(List<Horaire> nouveaux) {
        Map<LocalDate, Horaire> parDate = new TreeMap<>();
        for (Horaire h : trouverTous()) {
            if (h.getDate() != null) {
                parDate.put(h.getDate(), h);
            }
        }
        for (Horaire h : nouveaux) {
            if (h.getDate() != null) {
                parDate.put(h.getDate(), h);
            }
        }
        JsonManager.ecrire(FICHIER, new ArrayList<>(parDate.values()));
    }
}