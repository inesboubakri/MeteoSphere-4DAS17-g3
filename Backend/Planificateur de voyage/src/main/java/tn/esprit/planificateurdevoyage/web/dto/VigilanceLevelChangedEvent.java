package tn.esprit.planificateurdevoyage.web.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;

/**
 * Message vigilance.level.changed publié par le microservice Signalements & Vigilance.
 * Son code écrit type, ancienNiveau et nouveauNiveau ; le contrat du projet dit previousLevel et newLevel.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VigilanceLevelChangedEvent(
        String zoneId,
        @JsonAlias("type") String typeRisque,
        @JsonAlias("ancienNiveau") String previousLevel,
        @JsonAlias("nouveauNiveau") String newLevel,
        Integer indice,
        String cause,
        Instant timestamp
) {
}
