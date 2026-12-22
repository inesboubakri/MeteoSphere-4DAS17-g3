package tn.esprit.air_et_sante.web.dto;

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

    @NotNull(message = "Le profil est obligatoire")
    private ProfilSante profil;

    @NotBlank(message = "Le message est obligatoire")
    @Size(max = 255, message = "255 caractères au maximum")
    private String message;

    @NotNull(message = "Le polluant est obligatoire")
    private Long pollutantId;
}
