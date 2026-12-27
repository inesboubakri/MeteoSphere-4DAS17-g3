package tn.esprit.ingestion.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "meteosphere.events";
    /** Publié par Ingestion. Chaque microservice abonné a sa propre file. */
    public static final String MEASUREMENTS_ROUTING_KEY = "measurement.received";

    /** Demandes de collecte, publiées par Prévisions. */
    public static final String COLLECTION_REQUESTS_QUEUE = "ingestion.collection.requests";
    public static final String COLLECTION_REQUESTS_ROUTING_KEY = "collection.request";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue collectionRequestsQueue() {
        return new Queue(COLLECTION_REQUESTS_QUEUE, true);
    }

    @Bean
    public Binding collectionRequestsBinding(Queue collectionRequestsQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(collectionRequestsQueue).to(eventsExchange).with(COLLECTION_REQUESTS_ROUTING_KEY);
    }
}
