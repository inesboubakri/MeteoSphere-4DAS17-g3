package tn.esprit.air_et_sante.web.dto;

import java.time.Instant;

// Zone (Air & Santé) + prévision de vent (lue dans PREVISION avec OpenFeign) + vent mesuré (reçu par RabbitMQ, ou null)
public record ZoneVentDTO(Long id, String nom, Forecast prevision, Mesure mesure) {

    /** Vitesse en km/h. */
    public record Mesure(double vitesseVent, Instant date) {
    }
}
