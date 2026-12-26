package tn.esprit.air_et_sante.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.*;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.SituationSante;
import tn.esprit.air_et_sante.domain.enums.StatutConseil;
import tn.esprit.air_et_sante.web.validator.Phrase;

/** Seuls le texte français et le statut se modifient. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConseilExterneDTO {

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private ProfilSante profil;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private SituationSante situation;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String texteOriginal;

    @Schema(example = "Surveillez les prévisions de qualité de l'air.")
    @NotBlank(message = "Le texte est obligatoire")
    @Size(min = 10, max = 400, message = "Entre 10 et 400 caractères")
    @Phrase
    private String texte;

    @Schema(example = "VERIFIE")
    @NotNull(message = "Le statut est obligatoire")
    private StatutConseil statut;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String source;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String url;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime dateImport;
}
