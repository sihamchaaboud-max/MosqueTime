package com.mosquetime.model;

// Une annonce de la mosquée (ex. : « Cours de Coran samedi après Maghrib »)
public class Annonce {

    private int id;
    private String texte;

    public Annonce() {
    }

    public Annonce(int id, String texte) {
        this.id = id;
        this.texte = texte;
    }

    public int getId() {
        return id;
    }

    public String getTexte() {
        return texte;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setTexte(String texte) {
        this.texte = texte;
    }
}
