package tn.esprit.air_et_sante.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.air_et_sante.web.dto.GeocodageResponse;

/** Recherche d'un vrai lieu par son nom (Open-Meteo, base libre GeoNames, sans clé). */
@FeignClient(name = "GEOCODAGE", url = "https://geocoding-api.open-meteo.com")
public interface GeocodageClient {

    @GetMapping("/v1/search?count=20&language=fr")
    GeocodageResponse chercher(@RequestParam("name") String nom);
}
