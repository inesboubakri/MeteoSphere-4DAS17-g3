package tn.esprit.air_et_sante.web.dto;

import tn.esprit.air_et_sante.web.validator.Phrase;
import tn.esprit.air_et_sante.domain.enums.SituationSante;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HealthAdviceDTO {

    private Long id;
    @NotNull(message = "Le niveau est obligatoire")
    private IndiceQualiteAir niveau;

    // Les cinq critères suivants sont facultatifs : aucun critère = conseil général, pour tout le monde
    private ProfilSante profil;
    private SituationSante situation;
    @Min(value = 0, message = "L'âge doit être compris entre 0 et 120")
    @Max(value = 120, message = "L'âge doit être compris entre 0 et 120")
    private Integer ageMin;
    @Min(value = 0, message = "L'âge doit être compris entre 0 et 120")
    @Max(value = 120, message = "L'âge doit être compris entre 0 et 120")
    private Integer ageMax;

    @NotBlank(message = "Le message est obligatoire")
    @Size(min = 10, max = 255, message = "Entre 10 et 255 caractères")
    @Phrase
    private String message;

    @Size(max = 255, message = "255 caractères au maximum")
    private String source;

    private Long pollutantId;
}
