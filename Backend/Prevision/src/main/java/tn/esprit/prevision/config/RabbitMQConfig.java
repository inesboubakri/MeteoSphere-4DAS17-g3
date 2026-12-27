package tn.esprit.prevision.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Un exchange commun et une queue par service consommateur : si deux services
 * écoutaient la même queue, chaque message n'arriverait qu'à l'un des deux.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "meteosphere.events";
    public static final String MEASUREMENT_RECEIVED = "measurement.received";
    public static final String FORECAST_UPDATED = "forecast.updated";
    /** Demande de mesures fraîches, lue par Ingestion. */
    public static final String COLLECTION_REQUEST = "collection.request";

    /** Queue propre à Prévisions. */
    public static final String MEASUREMENT_QUEUE = "prevision.measurement.queue";
    /** Queue déjà écoutée par Air & Santé, reliée ici à l'exchange. */
    public static final String AIR_FORECAST_QUEUE = "forecastQueue";

    @Bean
    public TopicExchange meteosphereExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue measurementQueue() {
        return new Queue(MEASUREMENT_QUEUE, true);
    }

    @Bean
    public Binding measurementBinding() {
        return BindingBuilder.bind(measurementQueue()).to(meteosphereExchange()).with(MEASUREMENT_RECEIVED);
    }

    @Bean
    public Queue airForecastQueue() {
        return new Queue(AIR_FORECAST_QUEUE, true);
    }

    @Bean
    public Binding airForecastBinding() {
        return BindingBuilder.bind(airForecastQueue()).to(meteosphereExchange()).with(FORECAST_UPDATED);
    }
}
