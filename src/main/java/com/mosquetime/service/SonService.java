package com.mosquetime.service;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import com.mosquetime.util.Session;

/**
 * Les sons d'adhan disponibles : celui livré avec l'application (adhan.wav)
 * et ceux que l'administrateur ajoute dans data/sons/ (fichiers .wav).
 * Un utilisateur connecté choisit son son ; sans connexion, c'est le son par défaut.
 *
 * Les messages des exceptions sont des clés de traduction (son.erreur_...).
 */
public class SonService {

    public static final String SON_PAR_DEFAUT = "adhan.wav";

    private static final String RESSOURCE_DEFAUT = "/audio/adhan.wav";
    private static final long TAILLE_MAX = 50L * 1024 * 1024;     // 50 Mo
    private static final String FICHIER_MOSQUEE = "mosquee.txt";   // nom du son choisi pour la mosquée

    private final Path dossier;
    private final PreferencesService preferences;     // null = préférences communes de l'application

    public SonService() {
        this(Paths.get("data", "sons"), null);
    }

    // Dossier choisi (utile pour les tests)
    public SonService(Path dossier) {
        this(dossier, null);
    }

    public SonService(Path dossier, PreferencesService preferences) {
        this.dossier = dossier;
        this.preferences = preferences;
    }

    // Le son par défaut, puis les sons ajoutés, triés par nom
    public List<String> sonsDisponibles() {
        List<String> noms = new ArrayList<>();
        noms.add(SON_PAR_DEFAUT);

        if (Files.isDirectory(dossier)) {
            try (Stream<Path> fichiers = Files.list(dossier)) {
                fichiers.map(p -> p.getFileName().toString())
                        .filter(SonService::estNomWav)
                        .filter(n -> !n.equalsIgnoreCase(SON_PAR_DEFAUT))
                        .sorted()
                        .forEach(noms::add);
            } catch (IOException e) {
                System.err.println("Dossier des sons illisible : " + e.getMessage());
            }
        }
        return noms;
    }

    // Le son à jouer pour l'adhan : le choix du compte connecté, sinon le son choisi par
    // l'administrateur pour la mosquée (ou le son de l'application s'il n'en a pas choisi)
    public String sonEffectif() {
        if (!Session.estConnecte()) {
            return sonDeLaMosquee();
        }
        PreferencesService source = (preferences != null) ? preferences : PreferencesService.partage();
        String choisi = source.sonDe(Session.getNom());
        return (choisi != null && sonsDisponibles().contains(choisi)) ? choisi : sonDeLaMosquee();
    }

    // Le son choisi par l'administrateur pour la mosquée (visiteurs et comptes sans choix)
    public String sonDeLaMosquee() {
        Path fichier = dossier.resolve(FICHIER_MOSQUEE);
        try {
            if (Files.isRegularFile(fichier)) {
                String nom = Files.readString(fichier, StandardCharsets.UTF_8).trim();
                if (sonsDisponibles().contains(nom)) {
                    return nom;
                }
            }
        } catch (IOException e) {
            System.err.println("Son de la mosquée illisible : " + e.getMessage());
        }
        return SON_PAR_DEFAUT;
    }

    // Ouvre le fichier du son (le nom est contrôlé : pas de chemin vers un autre dossier)
    public InputStream ouvrir(String nom) throws IOException {
        if (SON_PAR_DEFAUT.equals(nom)) {
            InputStream flux = SonService.class.getResourceAsStream(RESSOURCE_DEFAUT);
            if (flux == null) {
                throw new FileNotFoundException("Fichier audio introuvable : " + RESSOURCE_DEFAUT);
            }
            return flux;
        }
        if (!estNomSur(nom)) {
            throw new FileNotFoundException("Nom de son invalide : " + nom);
        }
        return Files.newInputStream(dossier.resolve(nom));
    }

    // ---------- Administration (utilisé par l'onglet des sons de l'administrateur) ----------

    // Ajoute un son après avoir vérifié que c'est un vrai WAV que Java sait lire
    public String ajouterSon(File source) throws IOException {
        exigerAdmin();
        String nom = source.getName();

        if (!estNomWav(nom)) {
            throw new IllegalArgumentException("son.erreur_format");
        }
        if (SON_PAR_DEFAUT.equalsIgnoreCase(nom)) {
            throw new IllegalArgumentException("son.erreur_nom");
        }
        if (source.length() > TAILLE_MAX) {
            throw new IllegalArgumentException("son.erreur_taille");
        }
        if (!estLisible(source)) {
            throw new IllegalArgumentException("son.erreur_illisible");
        }

        Files.createDirectories(dossier);
        Files.copy(source.toPath(), dossier.resolve(nom), StandardCopyOption.REPLACE_EXISTING);
        return nom;
    }

    public void supprimerSon(String nom) throws IOException {
        exigerAdmin();
        if (SON_PAR_DEFAUT.equals(nom)) {
            throw new IllegalArgumentException("son.erreur_defaut");
        }
        if (!estNomSur(nom)) {
            throw new IllegalArgumentException("son.erreur_nom");
        }
        Files.deleteIfExists(dossier.resolve(nom));
    }

    // Choisit le son de l'adhan de la mosquée (joué pour les visiteurs et les comptes sans choix)
    public void definirSonDeLaMosquee(String nom) throws IOException {
        exigerAdmin();
        if (nom == null || !sonsDisponibles().contains(nom)) {
            throw new IllegalArgumentException("son.erreur_nom");
        }
        Files.createDirectories(dossier);
        Files.writeString(dossier.resolve(FICHIER_MOSQUEE), nom, StandardCharsets.UTF_8);
    }

    // ---------- Contrôles ----------

    // Seul l'administrateur connecté peut ajouter, supprimer ou choisir un son
    private static void exigerAdmin() {
        if (!Session.estAdmin()) {
            throw new IllegalStateException("auth.erreur_droits");
        }
    }

    static boolean estNomWav(String nom) {
        return nom != null && nom.toLowerCase().endsWith(".wav");
    }

    private static boolean estNomSur(String nom) {
        return estNomWav(nom) && Paths.get(nom).getFileName().toString().equals(nom);
    }

    // Un MP3 ou un MP4 renommé en .wav n'est pas lisible : on le refuse
    static boolean estLisible(File fichier) {
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(fichier)) {
            return audio.getFormat() != null;
        } catch (UnsupportedAudioFileException | IOException e) {
            return false;
        }
    }
}
