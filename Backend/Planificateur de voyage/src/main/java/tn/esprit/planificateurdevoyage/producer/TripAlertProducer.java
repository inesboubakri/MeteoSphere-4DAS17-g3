package tn.esprit.planificateurdevoyage.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.config.RabbitMQConfig;
import tn.esprit.planificateurdevoyage.web.dto.TripWeatherAlertEvent;
import tools.jackson.databind.json.JsonMapper;

/** Publie les événements trip.weather.alert en JSON texte sur l'exchange meteosphere.events. */
@Slf4j
@Service
@RequiredArgsConstructor
public class TripAlertProducer {

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public void publier(TripWeatherAlertEvent event) {
        String message = jsonMapper.writeValueAsString(event);
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.TRIP_WEATHER_ALERT, message);
            log.info("Alerte voyage envoyée à RabbitMQ ({}): {}", RabbitMQConfig.TRIP_WEATHER_ALERT, message);
        } catch (AmqpException e) {
            // Une panne de RabbitMQ ne doit pas faire échouer la requête REST métier.
            log.error("trip.weather.alert non publié (RabbitMQ indisponible) : {}", message, e);
        }
    }
}
