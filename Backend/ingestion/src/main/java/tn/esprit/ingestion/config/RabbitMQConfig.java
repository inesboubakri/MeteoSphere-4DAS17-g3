
package tn.esprit.ingestion.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
@EnableRabbit
@Configuration
@ConditionalOnProperty(
        name = "ingestion.messaging.enabled",
        havingValue = "true"
)
public class RabbitMQConfig {

    public static final String EXCHANGE = "meteosphere.events";

    public static final String MEASUREMENTS_QUEUE =
            "ingestion.measurements.queue";

    public static final String MEASUREMENTS_ROUTING_KEY =
            "measurement.received";

    public static final String COLLECTION_REQUESTS_QUEUE =
            "ingestion.collection.requests";

    public static final String COLLECTION_REQUESTS_ROUTING_KEY =
            "collection.request";

    @Bean
    public TopicExchange ingestionExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    // Queue existante pour les mesures
    @Bean
    public Queue measurementsQueue() {
        return new Queue(MEASUREMENTS_QUEUE, true);
    }

    @Bean
    public Binding measurementsBinding(
            Queue measurementsQueue,
            TopicExchange ingestionExchange) {
        return BindingBuilder
                .bind(measurementsQueue)
                .to(ingestionExchange)
                .with(MEASUREMENTS_ROUTING_KEY);
    }

    // Nouvelle Queue pour les demandes de Prévisions
    @Bean
    public Queue collectionRequestsQueue() {
        return new Queue(COLLECTION_REQUESTS_QUEUE, true);
    }

    @Bean
    public Binding collectionRequestsBinding(
            Queue collectionRequestsQueue,
            TopicExchange ingestionExchange) {
        return BindingBuilder
                .bind(collectionRequestsQueue)
                .to(ingestionExchange)
                .with(COLLECTION_REQUESTS_ROUTING_KEY);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory factory) {
        return new RabbitTemplate(factory);
    }
}
