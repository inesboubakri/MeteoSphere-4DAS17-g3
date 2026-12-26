package tn.esprit.air_et_sante.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** historique : échanges précédents, gardés par le navigateur et jamais enregistrés. */
public record QuestionDTO(
        @NotBlank(message = "Écrivez une question") @Size(min = 3, max = 500, message = "Entre 3 et 500 caractères") String question,
        @NotNull(message = "Choisissez une zone") Long zoneId,
        @Size(max = 8, message = "Historique trop long") List<@Valid Echange> historique) {

    public record Echange(boolean parAssistant, @NotNull @Size(max = 4000) String texte) {
    }

    /** Une question de santé ne doit pas apparaître dans les journaux. */
    @Override
    public String toString() {
        return "QuestionDTO[zoneId=" + zoneId + "]";
    }
}
