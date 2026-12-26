package tn.esprit.air_et_sante.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.config.RabbitMQConfig;
import tn.esprit.air_et_sante.web.dto.ChangementQualiteEvent;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class AirQualityProducer {

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    /** Publie air.quality.changed en JSON, sans savoir qui le lit. RabbitMQ arrêté ne doit pas empêcher d'enregistrer une mesure. */
    public void publier(ChangementQualiteEvent evenement) {
        try {
            String message = jsonMapper.writeValueAsString(evenement);
            rabbitTemplate.convertAndSend(RabbitMQConfig.EVENTS_EXCHANGE, RabbitMQConfig.AIR_QUALITY_CHANGED, message);
            log.info("Notification envoyee a RabbitMQ : {}", message);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ indisponible : {}", e.getMessage());
        }
    }
}
