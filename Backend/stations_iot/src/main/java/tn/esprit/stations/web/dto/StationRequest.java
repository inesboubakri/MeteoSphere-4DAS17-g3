package tn.esprit.stations.web.dto;

import jakarta.validation.constraints.*;
import tn.esprit.stations.domain.StatutStation;

public record StationRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
        @NotNull @Pattern(regexp = "[A-Z]{3}(-\\d{2})?", message = "code de zone, par exemple TUN ou TUN-01") String zoneId,
        @NotNull StatutStation statut) {
}
