package tn.esprit.planificateurdevoyage.web.dto;

import java.time.Instant;

/** Message trip.weather.alert publié par le microservice Voyages sur l'exchange meteosphere.events. */
public record TripWeatherAlertEvent(
        String tripId,
        String userId,
        String titreVoyage,
        String destination,
        String typeAlerte,
        String severite,
        String message,
        Double scoreMeteo,
        Instant timestamp
) {
}
