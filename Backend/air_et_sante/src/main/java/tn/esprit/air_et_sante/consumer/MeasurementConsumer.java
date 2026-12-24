package tn.esprit.air_et_sante.consumer;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.config.RabbitMQConfig;

@Service
public class MeasurementConsumer {

    @RabbitListener(queues = RabbitMQConfig.MEASUREMENT_QUEUE)
    public void recevoirNotification(String message) {
        System.out.println("===========================");
        System.out.println(" NOUVELLE MESURE ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("===========================");
    }
}
