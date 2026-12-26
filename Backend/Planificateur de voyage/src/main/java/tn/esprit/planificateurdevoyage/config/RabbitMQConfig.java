package tn.esprit.planificateurdevoyage.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exchange commun meteosphere.events et queues propres au microservice Voyages :
 * chaque microservice consommateur possède sa propre queue pour recevoir tous
 * les événements publiés sur le même routing key.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "meteosphere.events";

    // Routing keys consommés
    public static final String FORECAST_UPDATED = "forecast.updated";
    public static final String VIGILANCE_LEVEL_CHANGED = "vigilance.level.changed";
    public static final String AIR_QUALITY_CHANGED = "air.quality.changed";

    // Routing key publié
    public static final String TRIP_WEATHER_ALERT = "trip.weather.alert";

    // Queues propres à Voyages
    public static final String FORECAST_QUEUE = "voyages.forecast.queue";
    public static final String VIGILANCE_QUEUE = "voyages.vigilance.queue";
    public static final String AIR_QUALITY_QUEUE = "voyages.air.queue";

    @Bean
    public TopicExchange meteosphereExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue voyagesForecastQueue() {
        return new Queue(FORECAST_QUEUE, true);
    }

    @Bean
    public Binding voyagesForecastBinding() {
        return BindingBuilder.bind(voyagesForecastQueue())
                .to(meteosphereExchange())
                .with(FORECAST_UPDATED);
    }

    @Bean
    public Queue voyagesVigilanceQueue() {
        return new Queue(VIGILANCE_QUEUE, true);
    }

    @Bean
    public Binding voyagesVigilanceBinding() {
        return BindingBuilder.bind(voyagesVigilanceQueue())
                .to(meteosphereExchange())
                .with(VIGILANCE_LEVEL_CHANGED);
    }

    @Bean
    public Queue voyagesAirQualityQueue() {
        return new Queue(AIR_QUALITY_QUEUE, true);
    }

    @Bean
    public Binding voyagesAirQualityBinding() {
        return BindingBuilder.bind(voyagesAirQualityQueue())
                .to(meteosphereExchange())
                .with(AIR_QUALITY_CHANGED);
    }
}
