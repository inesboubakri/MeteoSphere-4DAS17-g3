package tn.esprit.signalements_vigilance.dto;

import tn.esprit.signalements_vigilance.entity.NotificationSubscription;
import tn.esprit.signalements_vigilance.enums.NotificationChannel;
import tn.esprit.signalements_vigilance.enums.RiskType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class SubscriptionDto {
    private SubscriptionDto() {}

    /** typeRisque null = tous les types ; canal par defaut APPLICATION ; actif par defaut true */
    public record Request(
            /** Rempli par le serveur a partir du token ; ignore s'il est envoye. */
            Long userId,
            @NotBlank @Size(max = 50) String zone,
            RiskType typeRisque,
            NotificationChannel canal,
            Boolean actif) {
        public Request de(Long abonne) {
            return new Request(abonne, zone, typeRisque, canal, actif);
        }
    }

    public record Response(Long id, Long userId, String zone, RiskType typeRisque,
                           NotificationChannel canal, Boolean actif) {
        public static Response from(NotificationSubscription s) {
            return new Response(s.getId(), s.getUserId(), s.getZone(), s.getTypeRisque(), s.getCanal(), s.getActif());
        }
    }
}
