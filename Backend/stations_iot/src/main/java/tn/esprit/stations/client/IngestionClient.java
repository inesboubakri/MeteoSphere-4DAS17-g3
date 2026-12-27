package tn.esprit.stations.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Appels synchrones d'Ingestion, trouvé dans Eureka par son nom.
 * Même principe qu'OpenFeign, mais non bloquant : OpenFeign ne fonctionne pas avec WebFlux.
 */
@HttpExchange("/api")
public interface IngestionClient {

    /** 404 si la zone n'existe pas. */
    @CircuitBreaker(name = "ingestion")
    @GetExchange("/monitored-zones/{code}")
    Mono<Zone> zone(@PathVariable String code);

    /** Les 100 dernières observations de toutes les zones : la météo réelle dont part le simulateur. */
    @CircuitBreaker(name = "ingestion")
    @GetExchange("/raw-observations/latest")
    Flux<Observation> dernieresObservations();

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Zone(String idZone, String nom) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Observation(String zoneId, String payload, Instant dateReception) {
    }
}
