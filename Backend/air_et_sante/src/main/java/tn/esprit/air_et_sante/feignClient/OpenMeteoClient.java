package tn.esprit.air_et_sante.feignClient;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.air_et_sante.web.dto.OpenMeteoResponse;

// API externe : elle n'est pas dans Eureka, on donne donc son URL
@FeignClient(name = "OPEN-METEO", url = "https://air-quality-api.open-meteo.com")
public interface OpenMeteoClient {

    @GetMapping("/v1/air-quality")
    OpenMeteoResponse getAirQuality(@RequestParam("latitude") Double latitude,
                                    @RequestParam("longitude") Double longitude,
                                    @RequestParam("current") String current,
                                    @RequestParam("timezone") String timezone);

    /** Plusieurs lieux en un seul appel : coordonnées séparées par des virgules (deux lieux au minimum). */
    @GetMapping("/v1/air-quality")
    List<OpenMeteoResponse> getAirQualities(@RequestParam("latitude") String latitudes,
                                            @RequestParam("longitude") String longitudes,
                                            @RequestParam("current") String current,
                                            @RequestParam("timezone") String timezone);
}
