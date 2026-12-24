package tn.esprit.air_et_sante.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.config.RabbitMQConfig;

@Service
public class AirQualityProducer {

    private final RabbitTemplate rabbitTemplate;

    public AirQualityProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.AIR_QUALITY_QUEUE, message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}
