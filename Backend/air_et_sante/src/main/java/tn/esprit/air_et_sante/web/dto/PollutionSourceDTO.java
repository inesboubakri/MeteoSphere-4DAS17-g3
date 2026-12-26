package tn.esprit.air_et_sante.web.dto;

import tn.esprit.air_et_sante.web.validator.NomValide;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PollutionSourceDTO {

    private Long id;
    @NotBlank(message = "Le nom de la source est obligatoire")
    @Size(min = 3, max = 100, message = "Entre 3 et 100 caractères")
    @NomValide
    private String nom;

    @NotNull(message = "Le type de source est obligatoire")
    private TypeSourcePollution type;

    @NotNull(message = "La latitude est obligatoire")
    @DecimalMin(value = "-90", message = "La latitude doit être comprise entre -90 et 90")
    @DecimalMax(value = "90", message = "La latitude doit être comprise entre -90 et 90")
    private Double latitude;

    @NotNull(message = "La longitude est obligatoire")
    @DecimalMin(value = "-180", message = "La longitude doit être comprise entre -180 et 180")
    @DecimalMax(value = "180", message = "La longitude doit être comprise entre -180 et 180")
    private Double longitude;

    @NotBlank(message = "Le type d'émission est obligatoire")
    @Size(min = 2, max = 100, message = "Entre 2 et 100 caractères")
    @NomValide
    private String typeEmission;

    @NotNull(message = "La zone est obligatoire")
    private Long zoneId;

    // Facultatif : aucun polluant à la création, inchangé à la modification s'il est absent
    private List<@NotNull(message = "L'identifiant du polluant est obligatoire") Long> pollutantIds;
}
