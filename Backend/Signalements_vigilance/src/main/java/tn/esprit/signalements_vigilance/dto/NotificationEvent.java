package tn.esprit.signalements_vigilance.dto;

import tn.esprit.signalements_vigilance.entity.Notification;
import tn.esprit.signalements_vigilance.enums.NotificationChannel;
import tn.esprit.signalements_vigilance.enums.RiskType;

import java.time.LocalDateTime;

/** Notification envoyee a un abonne. */
public record NotificationEvent(Long id, LocalDateTime envoyeLe, Long userId, NotificationChannel canal,
                                String zone, RiskType typeRisque, String titre, String message, boolean lue) {
    public static NotificationEvent from(Notification n) {
        return new NotificationEvent(n.getId(), n.getEnvoyeLe(), n.getUserId(), n.getCanal(),
                n.getZone(), n.getTypeRisque(), n.getTitre(), n.getMessage(), n.isLue());
    }
}
