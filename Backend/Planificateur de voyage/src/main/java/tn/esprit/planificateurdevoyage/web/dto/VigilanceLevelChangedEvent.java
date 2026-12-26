package tn.esprit.planificateurdevoyage.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;

/** Message vigilance.level.changed publié par le microservice Signalements & Vigilance. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VigilanceLevelChangedEvent(
        String zoneId,
        String typeRisque,
        String previousLevel,
        String newLevel,
        Integer indice,
        String cause,
        Instant timestamp
) {
}
