package tn.esprit.air_et_sante.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Publiée par Air & Santé (air.quality.changed)
    public static final String AIR_QUALITY_QUEUE = "airQualityQueue";
    // Publiée par Ingestion (measurement.received)
    public static final String MEASUREMENT_QUEUE = "measurementQueue";
    // Publiée par Prévisions (forecast.updated)
    public static final String FORECAST_QUEUE = "forecastQueue";

    @Bean
    public Queue airQualityQueue() {
        return new Queue(AIR_QUALITY_QUEUE, true);
    }

    @Bean
    public Queue measurementQueue() {
        return new Queue(MEASUREMENT_QUEUE, true);
    }

    @Bean
    public Queue forecastQueue() {
        return new Queue(FORECAST_QUEUE, true);
    }
}
