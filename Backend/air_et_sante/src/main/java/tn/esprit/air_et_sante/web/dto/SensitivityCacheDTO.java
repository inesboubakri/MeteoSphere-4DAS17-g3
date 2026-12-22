package tn.esprit.air_et_sante.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SensitivityCacheDTO {

    private Long id;
    @NotNull(message = "L'utilisateur est obligatoire")
    private Long userId;

    @NotNull(message = "Le profil est obligatoire")
    private ProfilSante profil;

    // Remplie par le serveur à chaque création ou modification
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime dateMiseAJour;

    // Facultatif : aucun polluant à la création, inchangé à la modification s'il est absent
    private List<@NotNull(message = "L'identifiant du polluant est obligatoire") Long> pollutantIds;
}
