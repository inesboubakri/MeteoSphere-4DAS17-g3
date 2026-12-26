package tn.esprit.air_et_sante.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Exchange commun à tous les microservices : il copie chaque événement dans la file de chaque abonné
    public static final String EVENTS_EXCHANGE = "meteosphere.events";
    // Événements échangés
    public static final String AIR_QUALITY_CHANGED = "air.quality.changed";
    public static final String MEASUREMENT_RECEIVED = "measurement.received";
    public static final String FORECAST_UPDATED = "forecast.updated";

    // Copie de nos air.quality.changed, pour les voir dans RabbitMQ. Chaque microservice abonné a sa propre file
    public static final String AIR_QUALITY_QUEUE = "airQualityQueue";
    // Interne à Air & Santé : emails d'alerte à envoyer
    public static final String AIR_ALERT_QUEUE = "airAlertQueue";
    // Publiée par Ingestion (measurement.received)
    public static final String MEASUREMENT_QUEUE = "measurementQueue";
    // Publiée par Prévisions (forecast.updated)
    public static final String FORECAST_QUEUE = "forecastQueue";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue airQualityQueue() {
        return new Queue(AIR_QUALITY_QUEUE, true);
    }

    @Bean
    public Queue airAlertQueue() {
        return new Queue(AIR_ALERT_QUEUE, true);
    }

    @Bean
    public Queue measurementQueue() {
        return new Queue(MEASUREMENT_QUEUE, true);
    }

    @Bean
    public Queue forecastQueue() {
        return new Queue(FORECAST_QUEUE, true);
    }

    @Bean
    public Binding airQualityBinding(Queue airQualityQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(airQualityQueue).to(eventsExchange).with(AIR_QUALITY_CHANGED);
    }

    @Bean
    public Binding measurementBinding(Queue measurementQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(measurementQueue).to(eventsExchange).with(MEASUREMENT_RECEIVED);
    }

    @Bean
    public Binding forecastBinding(Queue forecastQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(forecastQueue).to(eventsExchange).with(FORECAST_UPDATED);
    }
}
