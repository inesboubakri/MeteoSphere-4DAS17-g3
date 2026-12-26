package tn.esprit.air_et_sante.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.web.dto.GeminiRequest;
import tn.esprit.air_et_sante.web.dto.GeminiResponse;

/** Intelligence artificielle de Google, utilisée seulement par l'assistant. */
@FeignClient(name = "GEMINI", url = "${gemini.url}")
public interface GeminiClient {

    @PostMapping("/v1beta/models/{modele}:generateContent")
    GeminiResponse generer(@PathVariable("modele") String modele, @RequestHeader("x-goog-api-key") String cle,
                           @RequestBody GeminiRequest requete);
}
