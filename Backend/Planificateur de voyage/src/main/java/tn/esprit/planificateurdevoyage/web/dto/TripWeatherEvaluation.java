package tn.esprit.planificateurdevoyage.web.dto;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.TripActivity;

/** Résultat de l'évaluation météo d'un voyage et de l'activation éventuelle du Plan B pluie. */
public record TripWeatherEvaluation(
        Trip trip,
        Double scoreMeteo,
        boolean alerteDeclenchee,
        String niveauRisque,
        String resume,
        List<ForecastDto> forecastsUtilisees,
        List<TripActivity> activitesRemplacees
) {
}
