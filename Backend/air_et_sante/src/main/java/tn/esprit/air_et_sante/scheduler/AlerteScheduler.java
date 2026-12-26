package tn.esprit.air_et_sante.scheduler;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.producer.AlerteProducer;
import tn.esprit.air_et_sante.service.IAlerteService;

/** Reprend les emails qui n'ont pas pu partir. */
@Component
@RequiredArgsConstructor
public class AlerteScheduler {

    private final IAlerteService alerteService;
    private final AlerteProducer alerteProducer;

    public int relancer() {
        List<Long> alertes = alerteService.enAttente();
        alertes.forEach(alerteProducer::envoyer);
        return alertes.size();
    }
}
