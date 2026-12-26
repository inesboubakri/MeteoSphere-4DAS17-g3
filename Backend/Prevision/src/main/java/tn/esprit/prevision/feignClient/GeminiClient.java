package tn.esprit.prevision.feignClient;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import tn.esprit.prevision.web.dto.GeminiRequest;
import tn.esprit.prevision.web.dto.GeminiResponse;

/** Intelligence artificielle de Google, utilisée seulement par l'assistant météo. */
@FeignClient(name = "GEMINI", url = "${gemini.url}")
public interface GeminiClient {

    @CircuitBreaker(name = "gemini", fallbackMethod = "sansIa")
    @PostMapping("/v1beta/models/{modele}:generateContent")
    GeminiResponse generer(@PathVariable("modele") String modele, @RequestHeader("x-goog-api-key") String cle,
                           @RequestBody GeminiRequest requete);

    /** Repli : réponse vide, l'assistant répond alors avec les prévisions enregistrées. */
    default GeminiResponse sansIa(String modele, String cle, GeminiRequest requete, Exception panne) {
        return new GeminiResponse(List.of());
    }
}
