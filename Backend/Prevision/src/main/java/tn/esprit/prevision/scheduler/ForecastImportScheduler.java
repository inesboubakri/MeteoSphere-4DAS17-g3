package tn.esprit.prevision.scheduler;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.prevision.service.IForecastImportService;

/** Import automatique : 10 secondes après le démarrage, puis toutes les heures. */
// ponytail: chaque instance importe ; avec deux instances, mettre prevision.import.actif=false sur la deuxième
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(name = "prevision.import.actif", havingValue = "true")
public class ForecastImportScheduler {

    private final IForecastImportService importService;

    @Scheduled(initialDelay = 10, fixedRate = 3600, timeUnit = TimeUnit.SECONDS)
    public void importer() {
        try {
            log.info("Import Open-Meteo terminé : {} prévisions", importService.importerTout());
        } catch (FeignException | CallNotPermittedException e) {
            log.error("Open-Meteo est injoignable, nouvel essai dans une heure");
        }
    }
}
