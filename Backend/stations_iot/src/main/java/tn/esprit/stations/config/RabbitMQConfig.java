package tn.esprit.stations.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "meteosphere.events";
    public static final String MEASUREMENT_RECEIVED = "measurement.received";

    /** Mesures envoyées en MQTT sur meteosphere/stations/{idStation}/measurements. */
    public static final String MQTT_QUEUE = "stations.mqtt.measurements";

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue mqttQueue() {
        return new Queue(MQTT_QUEUE, true);
    }

    /**
     * Le plugin MQTT de RabbitMQ dépose les messages dans son exchange « amq.topic », en remplaçant « / » par « . ».
     * Sans ce plugin, la queue reste vide et le HTTP fonctionne normalement.
     */
    @Bean
    Binding mqttBinding(Queue mqttQueue) {
        return new Binding(mqttQueue.getName(), Binding.DestinationType.QUEUE, "amq.topic", "meteosphere.stations.*.measurements", null);
    }
}
