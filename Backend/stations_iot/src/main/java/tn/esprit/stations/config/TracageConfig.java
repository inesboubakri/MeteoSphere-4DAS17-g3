package tn.esprit.stations.config;

import io.micrometer.tracing.exporter.SpanExportingPredicate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TracageConfig {

    /** Les échanges réguliers avec Eureka cacheraient les vraies requêtes dans Zipkin. */
    @Bean
    SpanExportingPredicate sansEureka() {
        return span -> !span.getTags().getOrDefault("http.url", "").contains("/eureka/");
    }
}
