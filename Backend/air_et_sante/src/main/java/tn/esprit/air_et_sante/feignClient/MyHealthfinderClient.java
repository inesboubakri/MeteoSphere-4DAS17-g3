package tn.esprit.air_et_sante.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.air_et_sante.web.dto.MyHealthfinderResponse;

/** Conseils de prévention du ministère américain de la Santé (sans clé). */
@FeignClient(name = "MYHEALTHFINDER", url = "https://odphp.health.gov")
public interface MyHealthfinderClient {

    @GetMapping("/myhealthfinder/api/v4/topicsearch.json?lang=en")
    MyHealthfinderResponse lireFiche(@RequestParam("TopicId") String id);
}
