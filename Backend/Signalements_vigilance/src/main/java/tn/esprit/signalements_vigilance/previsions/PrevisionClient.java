package tn.esprit.signalements_vigilance.previsions;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/** name = nom du service dans Eureka. /api = context-path de Prevision. */
@FeignClient(name = "prevision")
public interface PrevisionClient {

    /** Pas de valeur de repli : sans Previsions, un signalement ne peut pas etre verifie (503). */
    @CircuitBreaker(name = "prevision")
    @GetMapping("/api/forecasts")
    List<ForecastDto> findAll();
}
