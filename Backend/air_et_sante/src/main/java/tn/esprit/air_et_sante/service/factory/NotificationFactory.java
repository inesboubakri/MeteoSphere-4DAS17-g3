package tn.esprit.air_et_sante.service.factory;

import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.service.observer.EmailNotificationObserver;
import tn.esprit.air_et_sante.service.observer.IAirReadingObserver;
import tn.esprit.air_et_sante.service.observer.SmsNotificationObserver;

/**
 * Patron GoF : FACTORY METHOD applique aux observateurs de notification.
 * Permet d'obtenir le bon canal de notification (email, sms, ...) sans exposer
 * les classes concretes au code appelant.
 */
@Component
public class NotificationFactory {

    private final EmailNotificationObserver emailNotificationObserver;
    private final SmsNotificationObserver smsNotificationObserver;

    public NotificationFactory(EmailNotificationObserver emailNotificationObserver,
                               SmsNotificationObserver smsNotificationObserver) {
        this.emailNotificationObserver = emailNotificationObserver;
        this.smsNotificationObserver = smsNotificationObserver;
    }

    public IAirReadingObserver creerObservateur(String canal) {
        if (canal == null) {
            throw new IllegalArgumentException("Le canal de notification est obligatoire");
        }
        return switch (canal.toUpperCase()) {
            case "EMAIL" -> emailNotificationObserver;
            case "SMS" -> smsNotificationObserver;
            default -> throw new IllegalArgumentException("Canal de notification inconnu : " + canal);
        };
    }
}
