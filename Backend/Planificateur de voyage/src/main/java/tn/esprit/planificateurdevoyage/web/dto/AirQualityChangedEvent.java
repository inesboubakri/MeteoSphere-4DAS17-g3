package tn.esprit.planificateurdevoyage.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;

/** Message air.quality.changed publié par le microservice Air & Santé. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AirQualityChangedEvent(
        String zoneId,
        String ville,
        String indice,
        String polluant,
        Double concentration,
        String message,
        Instant timestamp
) {
}
