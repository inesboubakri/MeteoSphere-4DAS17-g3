package tn.esprit.stations.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.stations.service.SensorService;
import tn.esprit.stations.service.SimulatorService;

/** block() est permis ici : ces tâches ont leur propre thread. */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "stations.scheduler.enabled", havingValue = "true")
public class StationsScheduler {

    private final SimulatorService simulator;
    private final SensorService sensors;

    @Scheduled(initialDelay = 40_000, fixedDelay = 60_000)
    void simuler() {
        try {
            Long mesures = simulator.simuler().block();
            if (mesures != null && mesures > 0) {
                log.info("Simulateur : {} mesures envoyées", mesures);
            }
        } catch (RuntimeException e) {
            log.warn("Simulateur en attente de la météo d'Ingestion : {}", e.getMessage());
        }
    }

    /** Commence après le simulateur, sinon chaque redémarrage déclarerait tous les capteurs silencieux. */
    @Scheduled(initialDelay = 240_000, fixedDelay = 60_000)
    void surveiller() {
        Long silencieux = sensors.signalerSilencieux().block();
        if (silencieux != null && silencieux > 0) {
            log.warn("{} capteur(s) silencieux : hors ligne", silencieux);
        }
    }
}
