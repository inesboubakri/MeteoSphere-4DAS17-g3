package tn.esprit.air_et_sante.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.config.RabbitMQConfig;

/** Dépose dans RabbitMQ le numéro de l'alerte à envoyer. */
@Service
@RequiredArgsConstructor
@Slf4j
public class AlerteProducer {

    private final RabbitTemplate rabbitTemplate;

    /** RabbitMQ arrêté : l'alerte reste « en attente » en base et sera reprise par AlerteScheduler. */
    public void envoyer(Long alerteId) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.AIR_ALERT_QUEUE, String.valueOf(alerteId));
        } catch (RuntimeException e) {
            log.warn("RabbitMQ indisponible, alerte {} en attente : {}", alerteId, e.getMessage());
        }
    }
}
