package tn.esprit.air_et_sante.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.air_et_sante.web.dto.CdcResponse;

/** Fiches du CDC, l'agence de santé publique américaine (contenu public, sans clé). */
@FeignClient(name = "CDC", url = "https://tools.cdc.gov")
public interface CdcClient {

    @GetMapping("/api/v2/resources/media/{id}/syndicate.json")
    CdcResponse lireFiche(@PathVariable("id") String id);
}
