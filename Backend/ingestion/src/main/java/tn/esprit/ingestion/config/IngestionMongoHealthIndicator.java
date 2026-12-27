package tn.esprit.ingestion.config;

import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IngestionMongoHealthIndicator implements HealthIndicator {
    private final MongoTemplate mongoTemplate;
    @Override public Health health() {
        try {
            mongoTemplate.getDb().runCommand(new Document("ping", 1));
            return Health.up().withDetail("mongodb", "Connexion MongoDB opérationnelle").build();
        } catch (Exception ex) {
            return Health.down().withDetail("mongodb", "MongoDB inaccessible").withException(ex).build();
        }
    }
}
