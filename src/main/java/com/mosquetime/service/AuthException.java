package com.mosquetime.service;

/**
 * Erreur d'authentification ou de gestion des comptes.
 * Le message est une clé de traduction (voir TextesUtilisateur), avec ses arguments éventuels.
 */
public class AuthException extends IllegalArgumentException {

    private final String cle;
    private final Object[] arguments;

    public AuthException(String cle, Object... arguments) {
        super(cle);
        this.cle = cle;
        this.arguments = arguments;
    }

    public String getCle() {
        return cle;
    }

    public Object[] getArguments() {
        return arguments;
    }
}
