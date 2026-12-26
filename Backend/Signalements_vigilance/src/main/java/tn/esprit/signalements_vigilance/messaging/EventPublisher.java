package tn.esprit.signalements_vigilance.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public EventPublisher(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
    }

    public void publish(String routingKey, Object event) {
        String message = jsonMapper.writeValueAsString(event);
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, routingKey, message);
            log.info("Message envoye [{}] : {}", routingKey, message);
        } catch (AmqpException e) {
            // une panne de RabbitMQ ne doit pas faire echouer la requete REST
            log.error("Message non envoye [{}] : RabbitMQ indisponible", routingKey, e);
        }
    }
}
