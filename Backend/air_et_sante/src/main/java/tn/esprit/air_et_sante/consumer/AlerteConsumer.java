package tn.esprit.air_et_sante.consumer;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.config.RabbitMQConfig;
import tn.esprit.air_et_sante.service.IAlerteService;

/** Lit la file des alertes et envoie les emails. */
@Service
@RequiredArgsConstructor
public class AlerteConsumer {

    private final IAlerteService alerteService;

    @RabbitListener(queues = RabbitMQConfig.AIR_ALERT_QUEUE)
    public void recevoir(String alerteId) {
        alerteService.envoyer(Long.valueOf(alerteId));
    }
}
