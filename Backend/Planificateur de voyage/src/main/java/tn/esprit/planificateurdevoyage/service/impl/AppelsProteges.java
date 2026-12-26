package tn.esprit.planificateurdevoyage.service.impl;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tn.esprit.planificateurdevoyage.feignClient.PrevisionClient;
import tn.esprit.planificateurdevoyage.feignClient.RefugeClient;
import tn.esprit.planificateurdevoyage.web.dto.ForecastDto;
import tn.esprit.planificateurdevoyage.web.dto.ShelterDto;

/**
 * Appels synchrones vers Prévisions et Refuges, protégés par un disjoncteur (réglages dans config-repo).
 * Repli : la dernière réponse reçue. S'il n'y en a pas encore, l'erreur est transmise (503) : on n'invente rien.
 */
// ponytail: gardées en mémoire, donc perdues au redémarrage ; Redis si Voyages tourne un jour en plusieurs instances
@Slf4j
@Component
@RequiredArgsConstructor
public class AppelsProteges {

    private final PrevisionClient previsionClient;
    private final RefugeClient refugeClient;
    private volatile List<ForecastDto> dernieresPrevisions;
    private volatile List<ShelterDto> derniersAbris;

    @CircuitBreaker(name = "prevision", fallbackMethod = "dernieresPrevisions")
    public List<ForecastDto> previsions() {
        dernieresPrevisions = previsionClient.findAllForecasts();
        return dernieresPrevisions;
    }

    @CircuitBreaker(name = "refuges", fallbackMethod = "derniersAbris")
    public List<ShelterDto> abris() {
        derniersAbris = refugeClient.findAllShelters();
        return derniersAbris;
    }

    private List<ForecastDto> dernieresPrevisions(Exception panne) throws Exception {
        return repli("Prévisions", dernieresPrevisions, panne);
    }

    private List<ShelterDto> derniersAbris(Exception panne) throws Exception {
        return repli("Refuges", derniersAbris, panne);
    }

    private static <T> List<T> repli(String service, List<T> derniere, Exception panne) throws Exception {
        if (derniere == null) {
            throw panne;
        }
        log.warn("{} ne répond pas ({}) : dernière réponse connue utilisée", service, panne.getMessage());
        return derniere;
    }
}
