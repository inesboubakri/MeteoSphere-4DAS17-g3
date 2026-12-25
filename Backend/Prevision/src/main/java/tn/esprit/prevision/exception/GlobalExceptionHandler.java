package tn.esprit.prevision.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
        return construireReponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return construireReponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(ConflictException ex) {
        return construireReponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    // ===================== Erreurs des appels Feign (atelier 3) =====================

    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> remoteNotFound(FeignException.NotFound ex) {
        return construireReponse(HttpStatus.NOT_FOUND, "Ressource distante introuvable : " + ex.getMessage());
    }

    // réponse JSON illisible pour le DTO -> 502
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> remoteUnreadable(DecodeException ex) {
        return construireReponse(HttpStatus.BAD_GATEWAY, "Réponse distante illisible : " + ex.getMessage());
    }

    // service arrêté ou absent d'Eureka (RetryableException hérite de FeignException) -> 503
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> remoteUnavailable(FeignException ex) {
        return construireReponse(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible : " + ex.getMessage());
    }

    private ResponseEntity<Map<String, Object>> construireReponse(HttpStatus statut, String message) {
        Map<String, Object> corps = new LinkedHashMap<>();
        corps.put("statut", statut.value());
        corps.put("message", message);
        corps.put("horodatage", LocalDateTime.now(ZoneId.systemDefault()));
        return ResponseEntity.status(statut).body(corps);
    }
}
