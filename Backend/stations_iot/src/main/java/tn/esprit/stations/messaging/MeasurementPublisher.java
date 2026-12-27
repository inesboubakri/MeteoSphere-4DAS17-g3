package tn.esprit.stations.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import tn.esprit.stations.config.RabbitMQConfig;
import tn.esprit.stations.domain.*;
import tn.esprit.stations.web.dto.MeasurementEvent;
import tools.jackson.databind.json.JsonMapper;

/** Envoie chaque mesure valide à Prévisions, Air & Santé et Signalements & Vigilance. */
@Component
@RequiredArgsConstructor
@Slf4j
public class MeasurementPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public Mono<Void> publier(Station station, Sensor sensor, Measurement mesure) {
        MeasurementEvent event = new MeasurementEvent("iot", station.getIdStation(), station.getZoneId(),
                sensor.getType().evenement, mesure.getValeur(), mesure.getUnite(), mesure.getTimestamp());
        // RabbitTemplate bloque : on l'éloigne des threads de WebFlux
        return Mono.fromRunnable(() -> envoyer(jsonMapper.writeValueAsString(event)))
                .subscribeOn(Schedulers.boundedElastic()).then();
    }

    /** RabbitMQ arrêté ne doit pas faire perdre la mesure : elle est déjà enregistrée. */
    private void envoyer(String json) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.MEASUREMENT_RECEIVED, json);
            log.info("measurement.received envoyé : {}", json);
        } catch (AmqpException e) {
            log.warn("measurement.received non envoyé : {}", e.getMessage());
        }
    }
}
