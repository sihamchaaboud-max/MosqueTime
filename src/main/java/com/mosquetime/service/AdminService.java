package com.mosquetime.service;

import java.util.ArrayList;
import java.util.List;

import com.mosquetime.model.Annonce;
import com.mosquetime.model.Theme;
import com.mosquetime.model.Verset;
import com.mosquetime.repository.AnnonceRepository;
import com.mosquetime.repository.ThemeRepository;
import com.mosquetime.repository.VersetRepository;
import com.mosquetime.util.Session;

/**
 * Logique de l'administration : gérer les versets, les annonces et les thèmes.
 * En cas d'erreur, on lance une IllegalArgumentException dont le message est
 * une clé de texte (ex. « erreur.vide ») que l'écran traduit.
 */
public class AdminService {

    private final ThemeRepository themeRepository = new ThemeRepository();
    private final VersetRepository versetRepository = new VersetRepository();
    private final AnnonceRepository annonceRepository = new AnnonceRepository();

    // ---------- Thèmes ----------

    public List<Theme> getThemes() {
        return new ArrayList<>(themeRepository.getTous());
    }

    public void ajouterTheme(String nom) {
        String propre = exiger(nom);
        verifierNomLibre(propre, -1);

        int id = 1;
        for (Theme t : themeRepository.getTous()) {
            id = Math.max(id, t.getId() + 1);
        }
        themeRepository.getTous().add(new Theme(id, propre));
        themeRepository.enregistrer();
    }

    public void modifierTheme(int id, String nom) {
        String propre = exiger(nom);
        Theme theme = trouverTheme(id);
        verifierNomLibre(propre, id);

        theme.setNom(propre);
        themeRepository.enregistrer();
    }

    public void supprimerTheme(int id) {
        Theme theme = trouverTheme(id);

        // On ne supprime pas un thème encore utilisé par des versets
        for (Verset v : versetRepository.getTous()) {
            if (v.getThemeId() == id) {
                throw new IllegalArgumentException("erreur.theme_utilise");
            }
        }
        themeRepository.getTous().remove(theme);
        themeRepository.enregistrer();
    }

    // Seul l'administrateur connecté peut ajouter, modifier ou supprimer un verset
    private static void exigerAdmin() {
        if (!Session.estAdmin()) {
            throw new IllegalArgumentException("acces.refuse");
        }
    }

    // ---------- Versets ----------

    public List<Verset> getVersets() {
        return new ArrayList<>(versetRepository.getTous());
    }

    public void ajouterVerset(int themeId, String texteArabe, String reference) {
        exigerAdmin();
        String texte = exiger(texteArabe);
        verifierTheme(themeId);

        int id = 1;
        for (Verset v : versetRepository.getTous()) {
            id = Math.max(id, v.getId() + 1);
        }
        versetRepository.getTous().add(new Verset(id, themeId, texte, nettoyer(reference)));
        versetRepository.enregistrer();
    }

    public void modifierVerset(int id, int themeId, String texteArabe, String reference) {
        exigerAdmin();
        String texte = exiger(texteArabe);
        verifierTheme(themeId);
        Verset verset = trouverVerset(id);

        verset.setThemeId(themeId);
        verset.setTexteArabe(texte);
        verset.setReference(nettoyer(reference));
        versetRepository.enregistrer();
    }

    public void supprimerVerset(int id) {
        exigerAdmin();
        Verset verset = trouverVerset(id);
        versetRepository.getTous().remove(verset);
        versetRepository.enregistrer();
    }

    // ---------- Annonces ----------

    public List<Annonce> getAnnonces() {
        return new ArrayList<>(annonceRepository.getTous());
    }

    public void ajouterAnnonce(String texte) {
        String propre = exiger(texte);

        int id = 1;
        for (Annonce a : annonceRepository.getTous()) {
            id = Math.max(id, a.getId() + 1);
        }
        annonceRepository.getTous().add(new Annonce(id, propre));
        annonceRepository.enregistrer();
    }

    public void modifierAnnonce(int id, String texte) {
        String propre = exiger(texte);
        Annonce annonce = trouverAnnonce(id);

        annonce.setTexte(propre);
        annonceRepository.enregistrer();
    }

    public void supprimerAnnonce(int id) {
        Annonce annonce = trouverAnnonce(id);
        annonceRepository.getTous().remove(annonce);
        annonceRepository.enregistrer();
    }

    // ---------- Outils internes ----------

    // Texte obligatoire : refuse le vide, enlève les espaces autour
    private static String exiger(String texte) {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("erreur.vide");
        }
        return texte.trim();
    }

    // Texte facultatif (la référence d'un verset) : jamais null
    private static String nettoyer(String texte) {
        return (texte == null) ? "" : texte.trim();
    }

    private void verifierNomLibre(String nom, int idAIgnorer) {
        for (Theme t : themeRepository.getTous()) {
            if (t.getId() != idAIgnorer && t.getNom().equalsIgnoreCase(nom)) {
                throw new IllegalArgumentException("erreur.existe");
            }
        }
    }

    private void verifierTheme(int themeId) {
        if (themeRepository.getParId(themeId) == null) {
            throw new IllegalArgumentException("erreur.theme_inconnu");
        }
    }

    private Theme trouverTheme(int id) {
        Theme theme = themeRepository.getParId(id);
        if (theme == null) {
            throw new IllegalArgumentException("erreur.selection");
        }
        return theme;
    }

    private Verset trouverVerset(int id) {
        for (Verset v : versetRepository.getTous()) {
            if (v.getId() == id) {
                return v;
            }
        }
        throw new IllegalArgumentException("erreur.selection");
    }

    private Annonce trouverAnnonce(int id) {
        for (Annonce a : annonceRepository.getTous()) {
            if (a.getId() == id) {
                return a;
            }
        }
        throw new IllegalArgumentException("erreur.selection");
    }
}
