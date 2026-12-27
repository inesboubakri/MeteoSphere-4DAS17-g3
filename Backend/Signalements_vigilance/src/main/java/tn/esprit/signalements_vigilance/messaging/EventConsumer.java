package tn.esprit.signalements_vigilance.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;
import tn.esprit.signalements_vigilance.service.DangerService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class EventConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventConsumer.class);

    private final DangerService dangers;
    private final JsonMapper jsonMapper;

    public EventConsumer(DangerService dangers, JsonMapper jsonMapper) {
        this.dangers = dangers;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE)
    public void recevoir(String message, @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String routingKey) {
        log.info("Message recu [{}] : {}", routingKey, message);
        if (!message.trim().startsWith("{")) {
            log.warn("Message ignore, ce n'est pas un objet JSON");
            return;
        }
        try {
            switch (routingKey) {
                case "forecast.updated" -> dangers.prevision(jsonMapper.readValue(message, EvenementRecu.Prevision.class));
                case "air.quality.changed" -> dangers.air(jsonMapper.readValue(message, EvenementRecu.Air.class));
                case "measurement.received" -> dangers.mesure(jsonMapper.readValue(message, EvenementRecu.Mesure.class));
                case "help.requested" -> dangers.demandeAide(jsonMapper.readValue(message, EvenementRecu.DemandeAide.class));
                default -> log.warn("Message ignore, evenement inconnu : {}", routingKey);
            }
        } catch (JacksonException e) {
            log.warn("Message ignore, JSON illisible : {}", e.getOriginalMessage());
        }
    }
}
