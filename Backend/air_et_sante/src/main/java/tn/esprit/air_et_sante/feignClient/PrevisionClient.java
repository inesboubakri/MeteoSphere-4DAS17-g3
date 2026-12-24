package tn.esprit.air_et_sante.feignClient;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.air_et_sante.web.dto.Forecast;

// name = nom du service dans Eureka
@FeignClient(name = "PREVISION")
public interface PrevisionClient {

    // chemin exact du contrôleur de Prévisions
    @GetMapping("/api/forecasts")
    List<Forecast> findAll();
}
