package tn.esprit.air_et_sante.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.web.dto.NominatimResponse;

/** Nom d'un lieu à partir de ses coordonnées (OpenStreetMap). */
@FeignClient(name = "NOMINATIM", url = "https://nominatim.openstreetmap.org")
public interface NominatimClient {

    @GetMapping(value = "/reverse?format=jsonv2&zoom=10&accept-language=fr", headers = "User-Agent=air-quality-student-app/1.0")
    NominatimResponse trouverNom(@RequestParam("lat") double latitude, @RequestParam("lon") double longitude);
}
