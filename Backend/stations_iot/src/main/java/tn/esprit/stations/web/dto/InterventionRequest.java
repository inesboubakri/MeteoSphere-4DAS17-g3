package tn.esprit.stations.web.dto;

import jakarta.validation.constraints.*;
import tn.esprit.stations.domain.TypeIntervention;

import java.time.LocalDate;

public record InterventionRequest(
        @NotBlank String idStation,
        @NotNull TypeIntervention type,
        @NotNull LocalDate dateIntervention,
        @Size(max = 1000) String description,
        @NotBlank @Size(max = 100) String technicien) {
}
