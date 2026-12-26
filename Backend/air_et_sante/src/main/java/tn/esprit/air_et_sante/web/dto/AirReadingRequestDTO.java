package tn.esprit.air_et_sante.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AirReadingRequestDTO {

    @NotNull(message = "La zone est obligatoire")
    private Long zoneId;

    @NotNull(message = "Le polluant est obligatoire")
    private Long pollutantId;

    @NotNull(message = "La concentration est obligatoire")
    @PositiveOrZero(message = "La concentration doit être positive ou nulle")
    @DecimalMax(value = "100000", message = "100 000 au maximum")
    private Double concentration;

    @NotNull(message = "La date de mesure est obligatoire")
    private LocalDateTime dateMesure;

    @NotNull(message = "La source du relevé est obligatoire")
    private SourceReleve source;

    // Facultatif : calculé à partir du seuil d'alerte du polluant s'il est absent
    private IndiceQualiteAir indice;
}
