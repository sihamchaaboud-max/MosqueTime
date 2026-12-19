package com.mosquetime.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mosquetime.model.Horaire;
import com.mosquetime.model.Priere;

/**
 * Appelle l'API Aladhan (gratuite, sans clé) pour récupérer les horaires de prière
 * d'un mois entier. Cette classe ne sauvegarde rien : elle renvoie seulement une liste
 * d'objets Horaire (un par jour), que HoraireSyncService enregistrera.
 */
public class PrayerTimesApi {

    private static final String ADRESSE = "https://api.aladhan.com/v1/calendarByCity";
    private static final int METHODE_MAROC = 21;
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    // Un seul client pour toute l'application, avec un délai maximum de connexion
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /**
     * Horaires de tous les jours d'un mois.
     * Lance IOException si internet est coupé, si l'API répond une erreur
     * ou si la réponse n'a pas la forme attendue.
     */
    public List<Horaire> chargerMois(String ville, String pays, YearMonth mois)
            throws IOException, InterruptedException {

        boolean maroc = estMaroc(pays);

        // 1. Construire l'adresse à appeler
        String url = ADRESSE + "/" + mois.getYear() + "/" + mois.getMonthValue()
                + "?city=" + encoder(ville)
                + "&country=" + encoder(maroc ? "Morocco" : pays);
        if (maroc) {
            url += "&method=" + METHODE_MAROC;   // méthode de calcul officielle du Maroc
        }

        // 2. Créer et envoyer la demande
        HttpRequest demande = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        HttpResponse<String> reponse = CLIENT.send(demande, HttpResponse.BodyHandlers.ofString());

        // 3. 200 = tout va bien
        if (reponse.statusCode() != 200) {
            throw new IOException("Réponse de l'API : " + reponse.statusCode());
        }

        // 4. Lire le JSON
        try {
            return lire(reponse.body());
        } catch (JsonParseException | IllegalStateException | NullPointerException
                | IndexOutOfBoundsException | java.time.format.DateTimeParseException e) {
            throw new IOException("Réponse de l'API illisible", e);
        }
    }

    // La réponse ressemble à : { "data": [ { "timings": { "Fajr": "05:41 (+01)", ... },
    //                                        "date": { "gregorian": { "date": "21-11-2026" } } }, ... ] }
    private static List<Horaire> lire(String json) {
        JsonArray jours = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("data");
        List<Horaire> resultat = new ArrayList<>();

        for (JsonElement element : jours) {
            JsonObject jour = element.getAsJsonObject();
            JsonObject heures = jour.getAsJsonObject("timings");
            String date = jour.getAsJsonObject("date").getAsJsonObject("gregorian")
                    .get("date").getAsString();

            Horaire horaire = new Horaire(LocalDate.parse(date, FORMAT_DATE));
            horaire.setHeure(Priere.FAJR, heure(heures, "Fajr"));
            horaire.setHeure(Priere.CHOROUK, heure(heures, "Sunrise"));
            horaire.setHeure(Priere.DHUHR, heure(heures, "Dhuhr"));
            horaire.setHeure(Priere.ASR, heure(heures, "Asr"));
            horaire.setHeure(Priere.MAGHRIB, heure(heures, "Maghrib"));
            horaire.setHeure(Priere.ISHA, heure(heures, "Isha"));
            resultat.add(horaire);
        }
        if (resultat.isEmpty()) {
            throw new IllegalStateException("Aucun jour dans la réponse");
        }
        return resultat;
    }

    // "05:41 (+01)" devient 05:41 : on garde seulement les 5 premiers caractères
    private static LocalTime heure(JsonObject heures, String nom) {
        return LocalTime.parse(heures.get(nom).getAsString().trim().substring(0, 5));
    }

    private static boolean estMaroc(String pays) {
        if (pays == null) {
            return false;
        }
        String p = pays.trim();
        return p.equalsIgnoreCase("Maroc") || p.equalsIgnoreCase("Morocco")
                || p.equalsIgnoreCase("MA") || p.equals("المغرب");
    }

    private static String encoder(String texte) {
        return URLEncoder.encode(texte.trim(), StandardCharsets.UTF_8);
    }
}