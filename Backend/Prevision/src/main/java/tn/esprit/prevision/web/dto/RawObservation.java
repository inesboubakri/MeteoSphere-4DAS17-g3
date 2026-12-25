package tn.esprit.prevision.web.dto;

import java.time.Instant;
import java.util.Map;

/** Copie du JSON renvoyé par Ingestion ; la température (°C) est lue dans contenu.temperature. */
public record RawObservation(String id, String zoneId, Instant dateObservation, Map<String, Object> contenu) {

    public Double temperature() {
        return contenu != null && contenu.get("temperature") instanceof Number n ? n.doubleValue() : null;
    }
}
