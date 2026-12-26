package tn.esprit.air_et_sante.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

// Copie du JSON de MyHealthfinder : les clés commencent par une majuscule
public record MyHealthfinderResponse(@JsonProperty("Result") Result result) {

    public record Result(@JsonProperty("Resources") Resources resources) {
    }

    public record Resources(@JsonProperty("Resource") List<Fiche> fiches) {
    }

    public record Fiche(@JsonProperty("AccessibleVersion") String url, @JsonProperty("Sections") Sections sections) {
    }

    public record Sections(@JsonProperty("section") List<Section> liste) {
    }

    public record Section(@JsonProperty("Content") String contenu) {
    }
}
