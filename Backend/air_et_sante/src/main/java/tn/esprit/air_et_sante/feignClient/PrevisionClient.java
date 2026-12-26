package tn.esprit.air_et_sante.feignClient;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.air_et_sante.web.dto.Forecast;

// name = nom du service dans Eureka
@FeignClient(name = "PREVISION")
public interface PrevisionClient {

    @CircuitBreaker(name = "prevision", fallbackMethod = "sansPrevision")
    // chemin exact du contrôleur de Prévisions
    @GetMapping("/api/forecasts")
    List<Forecast> findAll();

    /** Repli si Prévisions est en panne : AirZoneServiceImpl utilise alors le dernier vent reçu par RabbitMQ. */
    default List<Forecast> sansPrevision(Exception panne) {
        return List.of();
    }
}
