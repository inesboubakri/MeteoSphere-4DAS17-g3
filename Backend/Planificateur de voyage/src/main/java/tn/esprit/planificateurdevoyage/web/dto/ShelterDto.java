package tn.esprit.planificateurdevoyage.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Copie du JSON renvoyé par le microservice Refuges & Entraide (GET /api/shelters). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ShelterDto(
        Long idShelter,
        String nom,
        Double latitude,
        Double longitude,
        String zoneId,
        Integer capacite,
        Integer placesLibres,
        Boolean ouvert
) {
}
