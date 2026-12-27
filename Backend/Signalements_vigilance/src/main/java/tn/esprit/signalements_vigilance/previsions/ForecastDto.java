package tn.esprit.signalements_vigilance.previsions;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/** Les champs du service Prevision dont on a besoin. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastDto(LocalDateTime dateCible, String typePrevision, Double temperature,
                          Double vitesseVent, Double precipitation, CityDto city) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CityDto(String nom, String zoneId) {}
}
