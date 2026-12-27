package tn.esprit.signalements_vigilance.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.time.LocalDateTime;

/** Les champs utiles des messages publies par les autres microservices. */
public final class EvenementRecu {

    private EvenementRecu() {}

    /** forecast.updated, publie par Previsions */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Prevision(String ville, String zoneId, String typePrevision, LocalDateTime dateCible,
                            Double temperature, Double vitesseVent, Double precipitation) {}

    /** air.quality.changed, publie par Air & Sante. zone est un nom : « Tunis » */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Air(String zone, String polluant, String nouveauNiveau) {}

    /** measurement.received, publie par Ingestion et Stations & IoT */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Mesure(String zoneId, String type, Double value, Instant timestamp) {}

    /** help.requested, publie par Refuges & Entraide */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DemandeAide(Long userId, String zoneId, String typeAide, String urgence) {}
}
