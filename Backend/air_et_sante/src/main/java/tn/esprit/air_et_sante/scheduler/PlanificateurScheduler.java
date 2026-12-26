package tn.esprit.air_et_sante.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.service.ITachePlanifieeService;

/**
 * Seul @Scheduled du microservice : il regarde en base quelles tâches doivent partir.
 * Une fréquence écrite dans une annotation ne pourrait pas changer sans redémarrer. Désactivé pendant les tests.
 */
@Component
@ConditionalOnProperty(name = "air.donnees.demarrage", havingValue = "true")
@RequiredArgsConstructor
public class PlanificateurScheduler {

    private final ITachePlanifieeService tachePlanifieeService;

    @Scheduled(initialDelay = 30_000, fixedDelay = 30_000)
    public void verifier() {
        tachePlanifieeService.executerTachesDues();
    }
}
