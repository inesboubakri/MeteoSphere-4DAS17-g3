package tn.esprit.air_et_sante.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.time.LocalTime;
import lombok.*;
import tn.esprit.air_et_sante.domain.enums.NomTache;
import tn.esprit.air_et_sante.domain.enums.UniteFrequence;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TachePlanifieeDTO {

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private NomTache nom;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String titre;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String description;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Intervalle le plus court accepté, en minutes")
    private Integer minimumMinutes;

    @Schema(description = "Toutes les combien d'unités", example = "10")
    @NotNull(message = "L'intervalle est obligatoire")
    @Min(value = 1, message = "L'intervalle doit être compris entre 1 et 1000")
    @Max(value = 1000, message = "L'intervalle doit être compris entre 1 et 1000")
    private Integer intervalle;

    @Schema(example = "MINUTES")
    @NotNull(message = "L'unité est obligatoire")
    private UniteFrequence unite;

    @Schema(description = "Heure de lancement, obligatoire si l'unité est JOURS", type = "string", example = "07:00")
    @JsonFormat(pattern = "HH:mm")
    private LocalTime heure;

    @Schema(description = "false : la tâche ne tourne plus toute seule", example = "true")
    @NotNull(message = "Indiquez si la tâche est active")
    private Boolean active;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime prochaineExecution;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime derniereExecution;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String dernierResultat;
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Boolean derniereReussie;
}
