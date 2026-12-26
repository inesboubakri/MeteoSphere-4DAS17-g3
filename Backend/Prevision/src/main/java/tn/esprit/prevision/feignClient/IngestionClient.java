package tn.esprit.prevision.feignClient;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.prevision.web.dto.RawObservation;

// name = nom du service dans Eureka
@FeignClient(name = "INGESTION", configuration = TokenInterceptor.class)
public interface IngestionClient {

    // chemin exact du contrôleur d'Ingestion
    @GetMapping("/api/raw-observations")
    List<RawObservation> findAll();
}
