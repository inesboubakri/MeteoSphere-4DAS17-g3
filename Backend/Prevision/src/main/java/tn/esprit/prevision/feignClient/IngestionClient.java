package tn.esprit.prevision.feignClient;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.prevision.web.dto.RawObservation;

// name = nom du service dans Eureka
@FeignClient(name = "ingestion", configuration = TokenInterceptor.class)
public interface IngestionClient {

    // chemin exact du contrôleur d'Ingestion
    // pas de valeur de repli : une précision ne s'invente pas, l'administrateur reçoit 503
    @CircuitBreaker(name = "ingestion")
    @GetMapping("/api/raw-observations")
    List<RawObservation> findByZone(@RequestParam("zoneId") String zoneId);
}
