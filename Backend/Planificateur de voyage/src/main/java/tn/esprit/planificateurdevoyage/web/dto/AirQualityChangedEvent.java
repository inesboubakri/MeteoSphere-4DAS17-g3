package tn.esprit.planificateurdevoyage.web.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;

/** Message air.quality.changed publié par le microservice Air & Santé, qui nomme ces champs « zone » et « nouveauNiveau ». */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AirQualityChangedEvent(
        String zoneId,
        @JsonAlias("zone") String ville,
        @JsonAlias("nouveauNiveau") String indice,
        String polluant,
        Double concentration,
        String message,
        Instant timestamp
) {
}
