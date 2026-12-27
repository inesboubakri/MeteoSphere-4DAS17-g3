package tn.esprit.prevision.web.dto;

import java.time.Instant;

/** Champs utiles d'une observation renvoyée par Ingestion ; température en °C. */
public record RawObservation(String zoneId, Double temperature, Instant dateReception) {
}
