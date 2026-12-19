package com.mosquetime.service;

import java.io.IOException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import com.mosquetime.model.Horaire;
import com.mosquetime.model.Mosquee;
import com.mosquetime.repository.HoraireRepository;
import com.mosquetime.util.Session;

/**
 * Synchronise les horaires de la mosquée affichée avec l'API, pour le mois en cours
 * et le mois suivant, puis les enregistre dans horaires.json.
 * Réservé à l'administrateur. Si l'API est injoignable, rien n'est modifié.
 *
 * Les messages des IllegalStateException sont des clés de texte (erreur_droits,
 * erreur_mosquee, erreur_ville) : SynchroHorairesPanel les traduit.
 */
public class HoraireSyncService {

    private final MosqueeService mosquees;
    private final HoraireRepository repository;
    private final PrayerTimesApi api;

    public HoraireSyncService(MosqueeService mosquees) {
        this(mosquees, new HoraireRepository(), new PrayerTimesApi());
    }

    public HoraireSyncService(MosqueeService mosquees, HoraireRepository repository, PrayerTimesApi api) {
        this.mosquees = mosquees;
        this.repository = repository;
        this.api = api;
    }

    // Ville et pays de la mosquée affichée, par exemple "Al Hoceima, Maroc" (null si aucune)
    public String lieu() {
        return mosquees.mosqueeActive().map(m -> {
            String pays = (m.getPays() == null || m.getPays().isBlank()) ? "" : ", " + m.getPays();
            return (m.getVille() == null ? "" : m.getVille()) + pays;
        }).orElse(null);
    }

    /** Renvoie le nombre de jours enregistrés. À appeler hors du thread Swing. */
    public int synchroniser() throws IOException, InterruptedException {
        if (!Session.estAdmin()) {
            throw new IllegalStateException("erreur_droits");
        }
        Mosquee mosquee = mosquees.mosqueeActive()
                .orElseThrow(() -> new IllegalStateException("erreur_mosquee"));
        if (mosquee.getVille() == null || mosquee.getVille().isBlank()) {
            throw new IllegalStateException("erreur_ville");
        }

        // Pays absent : on suppose le Maroc (comme dans mosquees.json)
        String pays = (mosquee.getPays() == null || mosquee.getPays().isBlank())
                ? "Maroc" : mosquee.getPays();

        YearMonth ceMois = YearMonth.now();
        List<Horaire> recus = new ArrayList<>();
        recus.addAll(api.chargerMois(mosquee.getVille(), pays, ceMois));
        recus.addAll(api.chargerMois(mosquee.getVille(), pays, ceMois.plusMonths(1)));

        // On n'écrit qu'une fois les DEUX mois bien reçus : jamais de moitié de mois
        repository.enregistrerTous(recus);
        return recus.size();
    }
}