package tn.esprit.air_et_sante.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.config.RabbitMQConfig;
import tn.esprit.air_et_sante.service.impl.VentRecu;
import tn.esprit.air_et_sante.web.dto.ForecastUpdatedEvent;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class ForecastConsumer {

    private final JsonMapper jsonMapper;
    private final VentRecu ventRecu;

    @RabbitListener(queues = RabbitMQConfig.FORECAST_QUEUE)
    public void recevoirNotification(String message) {
        log.info("Nouvelle prévision reçue : {}", message);
        try {
            ForecastUpdatedEvent event = jsonMapper.readValue(message, ForecastUpdatedEvent.class);
            if (event != null) {
                ventRecu.retenir(event);
            }
        } catch (JacksonException e) {
            log.warn("forecast.updated ignoré, JSON illisible : {}", e.getOriginalMessage());
        }
    }
}
