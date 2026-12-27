package tn.esprit.stations.web.dto;

import jakarta.validation.constraints.*;

import java.time.Instant;

/** Mesure envoyée par un capteur, en HTTP ou en MQTT. Sans date, c'est maintenant. */
public record MeasurementRequest(@NotBlank String idSensor, @NotNull Double valeur, Instant timestamp) {
}
