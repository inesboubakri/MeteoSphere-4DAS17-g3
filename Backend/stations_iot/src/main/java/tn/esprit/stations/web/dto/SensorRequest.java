package tn.esprit.stations.web.dto;

import jakarta.validation.constraints.*;
import tn.esprit.stations.domain.StatutStation;
import tn.esprit.stations.domain.TypeCapteur;

/** L'unité n'est pas demandée : elle dépend du type. */
public record SensorRequest(@NotBlank String idStation, @NotNull TypeCapteur type, @NotNull StatutStation statut, boolean simule) {
}
