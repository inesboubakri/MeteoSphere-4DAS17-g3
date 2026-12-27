package tn.esprit.ingestion.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.ingestion.web.dto.airsante.PollutantDTO;

import java.util.List;

/** Appel synchrone de Air & Santé, trouvé dans Eureka par son nom. */
@FeignClient(name = "air-et-sante", configuration = TokenInterceptor.class)
public interface AirSanteClient {

    /** Polluants et seuils d'alerte. Pas de valeur de repli : un seuil ne s'invente pas (503). */
    @CircuitBreaker(name = "air-et-sante")
    @GetMapping("/api/pollutants")
    List<PollutantDTO> getPollutants();
}
