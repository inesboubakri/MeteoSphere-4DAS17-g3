package tn.esprit.air_et_sante.web.dto;

import java.time.Instant;

/** Message measurement.received publié par Ingestion et Stations & IoT. */
public record MeasurementEvent(String source, String sourceId, String zoneId, String type, Double value, String unit,
                               Instant timestamp) {
}
