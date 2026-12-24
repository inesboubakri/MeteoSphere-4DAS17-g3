package tn.esprit.air_et_sante.web.dto;

import java.time.LocalDateTime;

// Copie du JSON renvoyé par le microservice Prévisions : les noms sont exactement les clés du JSON
public record Forecast(Long idForecast, LocalDateTime datePrevision, Double vitesseVent, City city) {
}
