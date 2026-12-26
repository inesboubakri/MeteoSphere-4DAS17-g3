package tn.esprit.planificateurdevoyage.feignClient;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.planificateurdevoyage.web.dto.CityDto;
import tn.esprit.planificateurdevoyage.web.dto.ForecastDto;

/**
 * Client OpenFeign synchrone vers le microservice Prévisions (résolu via Eureka).
 * Permet de récupérer la météo réelle des étapes d'un voyage.
 */
@FeignClient(name = "PREVISION")
public interface PrevisionClient {

    @GetMapping("/api/forecasts")
    List<ForecastDto> findAllForecasts();

    @GetMapping("/api/cities")
    List<CityDto> findAllCities();
}
