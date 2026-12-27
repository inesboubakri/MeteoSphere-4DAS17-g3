package tn.esprit.ingestion.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.ingestion.domain.Provider;
import tn.esprit.ingestion.repository.IngestionJobRepository;
import tn.esprit.ingestion.repository.ProviderRepository;
import tn.esprit.ingestion.service.IngestionService;
import java.time.Duration;
import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "ingestion.scheduler.enabled", havingValue = "true")
public class ProviderCollectionScheduler {
    private final ProviderRepository providers;
    private final IngestionJobRepository jobs;
    private final IngestionService service;

    @Scheduled(fixedDelayString = "${ingestion.scheduler.polling-ms:30000}")
    public void collectDueProviders() {
        Instant now = Instant.now();
        for (Provider provider : providers.findByActifTrue()) {
            Instant last = jobs.findTopByIdProviderOrderByDateDebutDesc(provider.getIdProvider())
                    .map(j -> j.getDateDebut()).orElse(Instant.EPOCH);
            if (Duration.between(last, now).getSeconds() >= provider.getFrequenceSecondes()) {
                try { service.launch(provider.getIdProvider()); }
                catch (Exception ex) { log.error("Collecte planifiée impossible pour {}: {}", provider.getNom(), ex.getMessage()); }
            }
        }
    }
}
