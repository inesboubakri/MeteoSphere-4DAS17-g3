package tn.esprit.ingestion.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.ingestion.service.IngestionService;

/** Collecte automatique, selon la fréquence de chaque source. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "ingestion.scheduler.enabled", havingValue = "true")
public class ProviderCollectionScheduler {

    private final IngestionService service;

    @Scheduled(initialDelay = 20_000, fixedDelayString = "${ingestion.scheduler.polling-ms:60000}")
    public void collectDueProviders() {
        service.collectSources(null);
    }
}
