package tn.esprit.prevision.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** cityId : ville affichée à l'écran, utilisée si la question n'en cite aucune. historique : gardé par le navigateur, jamais enregistré. */
public record QuestionDTO(
        @NotBlank @Size(min = 3, max = 500) String question,
        Long cityId,
        @Size(max = 8) List<@Valid Echange> historique) {

    public record Echange(boolean parAssistant, @NotNull @Size(max = 4000) String texte) {
    }
}
