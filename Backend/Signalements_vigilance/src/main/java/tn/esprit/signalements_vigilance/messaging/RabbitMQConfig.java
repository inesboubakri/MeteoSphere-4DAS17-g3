package tn.esprit.signalements_vigilance.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "meteosphere.events";
    public static final String QUEUE = "signalements.queue";

    /** Messages consommes par ce service. */
    private static final List<String> KEYS = List.of(
            "measurement.received", "forecast.updated", "air.quality.changed", "help.requested");

    @Bean
    public Declarables signalementsDeclarables() {
        TopicExchange exchange = new TopicExchange(EXCHANGE, true, false);
        Queue queue = new Queue(QUEUE, true);
        Declarables declarables = new Declarables(exchange, queue);
        for (String key : KEYS) {
            Binding binding = BindingBuilder.bind(queue).to(exchange).with(key);
            declarables.getDeclarables().add(binding);
        }
        return declarables;
    }
}
