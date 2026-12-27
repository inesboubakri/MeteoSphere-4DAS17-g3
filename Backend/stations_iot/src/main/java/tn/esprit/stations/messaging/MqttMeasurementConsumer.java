package tn.esprit.stations.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.stations.config.RabbitMQConfig;
import tn.esprit.stations.service.MeasurementService;
import tn.esprit.stations.web.dto.MeasurementRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

/** Mesures arrivées en MQTT : mêmes contrôles qu'en HTTP. */
@Component
@RequiredArgsConstructor
@Slf4j
public class MqttMeasurementConsumer {

    private final MeasurementService service;
    private final JsonMapper jsonMapper;

    @RabbitListener(queues = RabbitMQConfig.MQTT_QUEUE)
    public void recevoir(Message recu) {
        String message = new String(recu.getBody(), StandardCharsets.UTF_8);
        String cle = recu.getMessageProperties().getReceivedRoutingKey();
        log.info("Mesure MQTT reçue [{}] : {}", cle, message);
        try {
            // meteosphere.stations.{idStation}.measurements ; block() est permis ici : ce thread appartient à RabbitMQ
            service.recevoir(jsonMapper.readValue(message, MeasurementRequest.class), cle.split("\\.")[2]).block();
        } catch (JacksonException e) {
            log.warn("Mesure MQTT ignorée, JSON illisible : {}", e.getOriginalMessage());
        } catch (ResponseStatusException e) {
            log.warn("Mesure MQTT refusée : {}", e.getReason());
        }
    }
}
