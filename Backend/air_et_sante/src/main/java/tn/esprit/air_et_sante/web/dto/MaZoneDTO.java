package tn.esprit.air_et_sante.web.dto;

import tn.esprit.air_et_sante.web.validator.NomValide;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Lieu que l'utilisateur veut suivre. */
public record MaZoneDTO(
        @NotBlank(message = "Le nom est obligatoire") @Size(min = 3, max = 100, message = "Entre 3 et 100 caractères")
        @NomValide String nom,
        @NotNull(message = "La latitude est obligatoire") @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull(message = "La longitude est obligatoire") @DecimalMin("-180") @DecimalMax("180") Double longitude) {
}
