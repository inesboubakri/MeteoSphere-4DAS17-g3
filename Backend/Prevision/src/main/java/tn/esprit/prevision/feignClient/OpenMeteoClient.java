package tn.esprit.prevision.feignClient;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.prevision.web.dto.OpenMeteoModelesResponse;
import tn.esprit.prevision.web.dto.OpenMeteoResponse;

// API externe gratuite, sans clé : elle n'est pas dans Eureka, d'où l'url
@FeignClient(name = "OPEN-METEO", url = "https://api.open-meteo.com")
public interface OpenMeteoClient {

    /** 24 prochaines heures et 7 jours, dans le fuseau demandé. */
    @CircuitBreaker(name = "open-meteo")
    @GetMapping("/v1/forecast?forecast_hours=24&forecast_days=7"
            + "&hourly=temperature_2m,relative_humidity_2m,wind_speed_10m,pressure_msl,precipitation,weather_code,visibility"
            + "&daily=temperature_2m_max,relative_humidity_2m_mean,wind_speed_10m_max,pressure_msl_mean,precipitation_sum,weather_code")
    OpenMeteoResponse previsions(@RequestParam("latitude") double latitude,
                                 @RequestParam("longitude") double longitude,
                                 @RequestParam("timezone") String timezone);

    /** Mêmes dates, températures seulement, pour les trois modèles du consensus. */
    @CircuitBreaker(name = "open-meteo", fallbackMethod = "sansModeles")
    @GetMapping("/v1/forecast?forecast_hours=24&forecast_days=7&hourly=temperature_2m&daily=temperature_2m_max"
            + "&models=ecmwf_ifs025,gfs_seamless,icon_seamless")
    OpenMeteoModelesResponse previsionsParModele(@RequestParam("latitude") double latitude,
                                                 @RequestParam("longitude") double longitude,
                                                 @RequestParam("timezone") String timezone);

    /** Repli : sans les trois modèles, la prévision d'Open-Meteo est utilisée telle quelle. */
    default OpenMeteoModelesResponse sansModeles(double latitude, double longitude, String timezone, Exception panne) {
        return new OpenMeteoModelesResponse(Map.of(), Map.of());
    }
}
