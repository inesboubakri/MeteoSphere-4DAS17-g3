package tn.esprit.air_et_sante.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.web.dto.OverpassResponse;

/** Usines, centrales, ports… connus d'OpenStreetMap. */
@FeignClient(name = "OVERPASS", url = "https://overpass-api.de")
public interface OverpassClient {

    @GetMapping(value = "/api/interpreter", headers = "User-Agent=air-quality-student-app/1.0")
    OverpassResponse interroger(@RequestParam("data") String requete);
}
