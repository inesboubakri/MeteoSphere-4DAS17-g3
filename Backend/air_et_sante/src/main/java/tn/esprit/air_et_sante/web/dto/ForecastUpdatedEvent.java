package tn.esprit.air_et_sante.web.dto;

import java.time.LocalDateTime;

/** Message forecast.updated publié par Prévisions ; les champs inutiles ici sont ignorés. */
public record ForecastUpdatedEvent(Long idForecast, Long cityId, String ville, LocalDateTime dateCible, Double vitesseVent) {
}
