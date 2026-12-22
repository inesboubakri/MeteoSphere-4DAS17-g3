package tn.esprit.air_et_sante.web.dto;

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
import tn.esprit.air_et_sante.domain.enums.TypeZone;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AirZoneDTO {

    private Long id;
    @NotBlank(message = "Le nom de la zone est obligatoire")
    @Size(max = 255, message = "255 caractères au maximum")
    private String nom;

    @NotNull(message = "La latitude est obligatoire")
    @DecimalMin(value = "-90", message = "La latitude doit être comprise entre -90 et 90")
    @DecimalMax(value = "90", message = "La latitude doit être comprise entre -90 et 90")
    private Double latitude;

    @NotNull(message = "La longitude est obligatoire")
    @DecimalMin(value = "-180", message = "La longitude doit être comprise entre -180 et 180")
    @DecimalMax(value = "180", message = "La longitude doit être comprise entre -180 et 180")
    private Double longitude;

    @NotNull(message = "Le type de zone est obligatoire")
    private TypeZone type;
}
