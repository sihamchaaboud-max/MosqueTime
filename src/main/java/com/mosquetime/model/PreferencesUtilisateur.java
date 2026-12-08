package com.mosquetime.model;

/** Choix d'un compte : langue, fond d'écran et son de l'adhan (null = pas de choix). */
public class PreferencesUtilisateur {

    private Langue langue;
    private String fond;
    private String son;

    public PreferencesUtilisateur() {
    }

    public Langue getLangue() {
        return langue;
    }

    public void setLangue(Langue langue) {
        this.langue = langue;
    }

    public String getFond() {
        return fond;
    }

    public void setFond(String fond) {
        this.fond = fond;
    }

    public String getSon() {
        return son;
    }

    public void setSon(String son) {
        this.son = son;
    }
}
