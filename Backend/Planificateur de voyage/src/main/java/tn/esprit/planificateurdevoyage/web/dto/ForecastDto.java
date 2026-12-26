package tn.esprit.planificateurdevoyage.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDateTime;

/** Copie du JSON renvoyé par le microservice Prévisions (GET /api/forecasts). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastDto(
        Long idForecast,
        LocalDateTime dateEmission,
        LocalDateTime dateCible,
        String typePrevision,
        Double temperature,
        Double temperatureCorrigee,
        Double humidite,
        Double vitesseVent,
        Double pression,
        Double precipitation,
        CityDto city
) {
    /** Température corrigée si disponible, sinon température brute du modèle. */
    public Double effectiveTemperature() {
        return temperatureCorrigee != null ? temperatureCorrigee : temperature;
    }
}
