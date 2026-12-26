package tn.esprit.planificateurdevoyage.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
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
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(ConflictException ex) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    // ===================== Erreurs des appels Feign =====================

    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> remoteNotFound(FeignException.NotFound ex) {
        return buildResponse(HttpStatus.NOT_FOUND, "Ressource distante introuvable : " + ex.getMessage());
    }

    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> remoteUnreadable(DecodeException ex) {
        return buildResponse(HttpStatus.BAD_GATEWAY, "Réponse distante illisible : " + ex.getMessage());
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> remoteUnavailable(FeignException ex) {
        return buildResponse(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible : " + ex.getMessage());
    }

    // disjoncteur ouvert : le service distant n'est même plus appelé pendant 30 secondes
    @ExceptionHandler(CallNotPermittedException.class)
    public ResponseEntity<Map<String, Object>> circuitOpen(CallNotPermittedException ex) {
        return buildResponse(HttpStatus.SERVICE_UNAVAILABLE,
                "Service « " + ex.getCausingCircuitBreakerName() + " » en panne, réessayez dans 30 secondes");
    }

    private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("statut", status.value());
        body.put("message", message);
        body.put("horodatage", LocalDateTime.now(ZoneId.systemDefault()));
        return ResponseEntity.status(status).body(body);
    }
}
