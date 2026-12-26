package tn.esprit.planificateurdevoyage.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.time.LocalDateTime;

/** Message forecast.updated publié par le microservice Prévisions. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastUpdatedEvent(
        String cause,
        Long idForecast,
        Long cityId,
        String ville,
        String zoneId,
        String typePrevision,
        LocalDateTime dateCible,
        Double temperature,
        Double vitesseVent,
        Double precipitation,
        Instant timestamp
) {
}
