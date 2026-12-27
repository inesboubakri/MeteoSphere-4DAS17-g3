package tn.esprit.signalements_vigilance.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.signalements_vigilance.entity.Notification;
import tn.esprit.signalements_vigilance.repository.NotificationRepository;
import tn.esprit.signalements_vigilance.dto.NotificationEvent;
import tn.esprit.signalements_vigilance.entity.NotificationSubscription;
import tn.esprit.signalements_vigilance.entity.Report;
import tn.esprit.signalements_vigilance.enums.RiskType;
import tn.esprit.signalements_vigilance.enums.VigilanceLevel;
import tn.esprit.signalements_vigilance.repository.NotificationSubscriptionRepository;
import tn.esprit.signalements_vigilance.messaging.EventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;


/**
 * Notifications : fonctionnalite du service (pas un service a part).
 * Declenchees quand le niveau de vigilance d'une zone change ou qu'un signalement grave est valide.
 * Elles sont enregistrees en base et affichees dans la cloche du site. Aucun email n'est envoye.
 */
@Service
@Transactional
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationSubscriptionRepository subscriptions;
    private final NotificationRepository notifications;

    private final EventPublisher events;

    public NotificationService(NotificationSubscriptionRepository subscriptions, NotificationRepository notifications,
                               EventPublisher events) {
        this.subscriptions = subscriptions;
        this.notifications = notifications;
        this.events = events;
    }

    /** Le niveau de vigilance d'une zone a change. */
    public List<NotificationEvent> onLevelChanged(String zone, RiskType type, VigilanceLevel previous,
                                                  VigilanceLevel current, int index) {
        String titre = "Vigilance " + current + " - " + zone;
        String message = String.format("Zone %s, risque %s : passage de %s à %s (indice %d/100).",
                zone, type, previous, current, index);
        events.publish("vigilance.level.changed", Map.of(
                "zoneId", zone,
                "type", type,
                "ancienNiveau", previous,
                "nouveauNiveau", current,
                "indice", index));
        return dispatch(zone, type, titre, message, null);
    }

    /** Un signalement grave (gravite >= 4) vient d'etre valide dans la zone. */
    public List<NotificationEvent> onSevereReportValidated(Report report) {
        String titre = "Signalement grave validé - " + report.getZoneId();
        String message = String.format("%s (gravite %d/5) signalé et validé dans la zone %s.",
                report.getType(), report.getGravite(), report.getZoneId());
        return dispatch(report.getZoneId(), report.getType(), titre, message, report.getUserId());
    }

    /** Une demande d'aide critique (help.requested, publie par Refuges) : les abonnes a tous les risques de la zone sont prevenus. */
    public void onHelpRequested(String zone, String typeAide, Long demandeur) {
        dispatch(zone, null, "Demande d'aide critique - " + zone,
                "Quelqu'un a besoin d'aide dans la zone " + zone + (typeAide == null ? "" : " (" + typeAide.toLowerCase() + ")")
                        + ". Vous pouvez proposer votre aide dans Refuges.", demandeur);
    }

    /** Dernieres notifications, plus recentes d'abord ; userId facultatif. */
    @Transactional(readOnly = true)
    public List<NotificationEvent> recent(Long userId, int limit) {
        return notifications.recentes(userId, PageRequest.of(0, Math.max(1, Math.min(limit, 200)))).stream()
                .map(NotificationEvent::from).toList();
    }

    public void marquerLues(Long userId) {
        notifications.marquerLues(userId);
    }

    public void clear() {
        notifications.deleteAllInBatch();
    }

    private List<NotificationEvent> dispatch(String zone, RiskType type, String titre, String message, Long excludedUserId) {
        // un utilisateur abonne deux fois a la meme zone (un risque et tous les risques) recoit une seule notification
        Map<Long, NotificationSubscription> abonnes = new LinkedHashMap<>();
        subscriptions.findMatching(zone, type).forEach(s -> abonnes.putIfAbsent(s.getUserId(), s));
        abonnes.remove(excludedUserId); // l'auteur n'est pas notifie de son propre signalement
        List<NotificationEvent> sent = new ArrayList<>();
        for (NotificationSubscription s : abonnes.values()) {
            Notification n = notifications.save(new Notification(s.getUserId(), s.getCanal(), zone, type, titre, message));
            log.info("[NOTIF {}] user={} : {} - {}", s.getCanal(), s.getUserId(), titre, message);
            sent.add(NotificationEvent.from(n));
        }
        return sent;
    }
}
