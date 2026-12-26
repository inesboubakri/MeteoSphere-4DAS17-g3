package tn.esprit.prevision.web.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import tn.esprit.prevision.domain.enums.TypePrevision;

/** Message forecast.updated lu par Air & Santé, Signalements et Voyages. La température est déjà corrigée. */
public record ForecastUpdatedEvent(String cause, Long idForecast, Long cityId, String ville, String zoneId,
                                   TypePrevision typePrevision, LocalDateTime dateCible, Double temperature,
                                   Double vitesseVent, Double precipitation, Instant timestamp) {
}
