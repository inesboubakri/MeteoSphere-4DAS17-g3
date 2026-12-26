package tn.esprit.signalements_vigilance.previsions;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/** name = nom du service dans Eureka. /api = context-path de Prevision. */
@FeignClient(name = "prevision")
public interface PrevisionClient {

    @GetMapping("/api/forecasts")
    List<ForecastDto> findAll();
}
