package tn.esprit.planificateurdevoyage.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Copie du JSON renvoyé par le microservice Prévisions pour une ville. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CityDto(
        Long idCity,
        String nom,
        String pays,
        Double latitude,
        Double longitude,
        String zoneId
) {
}
