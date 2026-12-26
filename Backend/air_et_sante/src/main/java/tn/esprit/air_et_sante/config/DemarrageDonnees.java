package tn.esprit.air_et_sante.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.scheduler.ImportOpenMeteoScheduler;

/** Au démarrage : données de départ, puis une première mise à jour. Désactivé pendant les tests. */
@Component
@ConditionalOnProperty(name = "air.donnees.demarrage", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DemarrageDonnees {

    private final DonneesInitiales donneesInitiales;
    private final ImportOpenMeteoScheduler importScheduler;

    @EventListener(ApplicationReadyEvent.class)
    public void preparer() {
        try {
            donneesInitiales.creer();
            importScheduler.importer();
        } catch (RuntimeException e) {
            // Sans Internet ou sans RabbitMQ, l'application démarre quand même ; prochain essai dans l'heure
            log.warn("[DEMARRAGE] Mise a jour des donnees impossible : {}", e.getMessage());
        }
    }
}
