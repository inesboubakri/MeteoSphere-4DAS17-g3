package tn.esprit.stations.web.dto;

import java.time.Instant;

/** Message measurement.received, au format commun à toute l'équipe. */
public record MeasurementEvent(String source, String sourceId, String zoneId, String type, Double value, String unit, Instant timestamp) {
}
