package com.mosquetime.model;

/**
 * Un compte. Le mot de passe n'est JAMAIS enregistré : seulement son empreinte (hash)
 * calculée avec un sel propre au compte.
 */
public class Utilisateur {

    private String login;
    private String sel;          // sel aléatoire (Base64)
    private String hash;         // empreinte PBKDF2 du mot de passe (Base64)
    private int iterations;      // nombre d'itérations utilisées pour ce compte
    private Role role = Role.UTILISATEUR;
    private boolean actif = true;

    public Utilisateur() {
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getSel() {
        return sel;
    }

    public void setSel(String sel) {
        this.sel = sel;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }

    public int getIterations() {
        return iterations;
    }

    public void setIterations(int iterations) {
        this.iterations = iterations;
    }

    public Role getRole() {
        return (role == null || role == Role.VISITEUR) ? Role.UTILISATEUR : role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public Utilisateur copie() {
        Utilisateur c = new Utilisateur();
        c.login = login;
        c.sel = sel;
        c.hash = hash;
        c.iterations = iterations;
        c.role = role;
        c.actif = actif;
        return c;
    }
}
