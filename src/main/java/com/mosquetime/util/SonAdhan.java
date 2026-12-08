package com.mosquetime.util;

import java.io.BufferedInputStream;
import java.io.InputStream;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.swing.SwingUtilities;

import com.mosquetime.service.SonService;

/**
 * Lecture du son de l'adhan.
 * Le son joué est celui du compte connecté (voir SonService), sinon celui livré avec
 * l'application : src/main/resources/audio/adhan.wav. Les fichiers doivent être des WAV
 * (Java Sound ne lit pas le MP3 sans bibliothèque externe).
 * Si le son choisi est illisible, le son par défaut est joué à la place.
 */
public class SonAdhan {

    private final SonService sons;

    private Clip clip;
    private Runnable quandTermine;

    public SonAdhan() {
        this(new SonService());
    }

    public SonAdhan(SonService sons) {
        this.sons = sons;
    }

    /**
     * Joue l'adhan. Le Runnable est exécuté dans le thread Swing (EDT)
     * quand le son est terminé, ou immédiatement si la lecture est impossible
     * (fichier absent, format non supporté) afin de ne jamais bloquer la
     * machine à états ADHAN -> ATTENTE.
     */
    public synchronized void jouer(Runnable quandTermine) {
        jouerSon(sons.sonEffectif(), quandTermine);
    }

    // Écoute d'un son précis (aperçu dans les paramètres) : aucune action à la fin
    public synchronized void jouerApercu(String nomSon) {
        jouerSon(nomSon, null);
    }

    private void jouerSon(String nom, Runnable fin) {

        arreter();
        this.quandTermine = fin;

        try {
            demarrer(nom);
            return;
        } catch (Exception e) {
            System.err.println("SonAdhan : lecture impossible de " + nom + " (" + e.getMessage() + ")");
            fermerClip();
        }

        // Repli : le son livré avec l'application
        if (!SonService.SON_PAR_DEFAUT.equals(nom)) {
            try {
                demarrer(SonService.SON_PAR_DEFAUT);
                return;
            } catch (Exception e) {
                System.err.println("SonAdhan : son par défaut illisible (" + e.getMessage() + ")");
                fermerClip();
            }
        }

        notifierFin();
    }

    private void demarrer(String nom) throws Exception {

        try (InputStream brut = sons.ouvrir(nom);
             AudioInputStream audio =
                     AudioSystem.getAudioInputStream(new BufferedInputStream(brut))) {

            final Clip nouveau = AudioSystem.getClip();
            clip = nouveau;

            // Chaque clip écoute uniquement ses propres événements :
            // un ancien clip arrêté ne peut pas déclencher la fin du nouveau
            nouveau.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    finDeLecture(nouveau);
                }
            });

            nouveau.open(audio);
            nouveau.start();
        }
    }

    // Arrêter l'adhan (sans déclencher le callback de fin)
    public synchronized void arreter() {

        quandTermine = null;
        fermerClip();
    }

    public synchronized boolean estEnLecture() {
        return clip != null && clip.isRunning();
    }

    // Appelé quand un clip s'arrête (ignoré si le clip a été remplacé ou arrêté à la main)
    private synchronized void finDeLecture(Clip source) {

        if (source != clip) {
            return;
        }

        fermerClip();
        notifierFin();
    }

    private void notifierFin() {

        Runnable action = quandTermine;
        quandTermine = null;

        if (action != null) {
            SwingUtilities.invokeLater(action);
        }
    }

    private void fermerClip() {

        if (clip != null) {
            Clip ancien = clip;
            clip = null;
            ancien.stop();
            ancien.close();
        }
    }
}
