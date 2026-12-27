package tn.esprit.stations.web.dto;

import jakarta.validation.constraints.NotNull;

public record CorrectionRequest(@NotNull Double valeur) {
}
