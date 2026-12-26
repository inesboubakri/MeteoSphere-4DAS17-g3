package tn.esprit.air_et_sante.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.air_et_sante.web.dto.TraductionResponse;

/** Traduction anglais vers français (MyMemory, sans clé, 5 000 caractères par jour). */
@FeignClient(name = "TRADUCTION", url = "https://api.mymemory.translated.net")
public interface TraductionClient {

    @GetMapping("/get?langpair=en%7Cfr")
    TraductionResponse traduire(@RequestParam("q") String texte);
}
