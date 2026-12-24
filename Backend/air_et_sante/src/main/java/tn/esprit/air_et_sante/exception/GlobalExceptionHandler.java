package tn.esprit.air_et_sante.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("statut", HttpStatus.NOT_FOUND.value());
        body.put("message", ex.getMessage());
        body.put("horodatage", LocalDateTime.now(ZoneId.systemDefault()));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("statut", HttpStatus.BAD_REQUEST.value());
        body.put("message", ex.getMessage());
        body.put("horodatage", LocalDateTime.now(ZoneId.systemDefault()));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // ===================== Erreurs des appels Feign =====================

    // le service distant a répondu 404 -> on renvoie 404 aussi (au lieu de 500)
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<String> remoteNotFound(FeignException.NotFound e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Ressource distante introuvable : " + e.getMessage());
    }

    // réponse JSON illisible pour le DTO -> 502
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<String> remoteUnreadable(DecodeException e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body("Réponse illisible : " + e.getMessage());
    }

    // service arrêté ou absent d'Eureka -> 503
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<String> remoteUnavailable(FeignException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Service distant indisponible : " + e.getMessage());
    }

    // Atelier 7 — Partie 5.3 : erreurs de validation (Bean Validation)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> erreurs = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(err ->
                erreurs.put(err.getField(), err.getDefaultMessage()));
        return ResponseEntity.badRequest().body(erreurs);
    }
}
