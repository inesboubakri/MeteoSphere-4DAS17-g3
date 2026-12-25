package tn.esprit.prevision.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.prevision.web.dto.OpenMeteoResponse;

// API externe gratuite, sans clé : elle n'est pas dans Eureka, d'où l'url
@FeignClient(name = "OPEN-METEO", url = "https://api.open-meteo.com")
public interface OpenMeteoClient {

    /** 24 prochaines heures et 7 jours, dans le fuseau demandé. */
    @GetMapping("/v1/forecast?forecast_hours=24&forecast_days=7"
            + "&hourly=temperature_2m,relative_humidity_2m,wind_speed_10m,pressure_msl,precipitation,weather_code"
            + "&daily=temperature_2m_max,relative_humidity_2m_mean,wind_speed_10m_max,pressure_msl_mean,precipitation_sum,weather_code")
    OpenMeteoResponse previsions(@RequestParam("latitude") double latitude,
                                 @RequestParam("longitude") double longitude,
                                 @RequestParam("timezone") String timezone);
}
