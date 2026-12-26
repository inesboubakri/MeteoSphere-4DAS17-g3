package tn.esprit.air_et_sante.web.dto;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

// JSON renvoyé par l'API Gemini ; content est absent si la réponse a été bloquée
public record GeminiResponse(List<Candidat> candidates) {

    public record Candidat(GeminiRequest.Contenu content) {
    }

    public String texte() {
        if (candidates == null || candidates.isEmpty() || candidates.get(0).content() == null
                || candidates.get(0).content().parts() == null) {
            return "";
        }
        return candidates.get(0).content().parts().stream().map(GeminiRequest.Partie::text)
                .filter(Objects::nonNull).collect(Collectors.joining()).trim();
    }
}
