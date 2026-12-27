package tn.esprit.stations.exception;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.function.client.WebClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;

import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    public record Erreur(Instant timestamp, int status, String error, String message, String path) {
    }

    @ExceptionHandler(WebExchangeBindException.class)
    ResponseEntity<Erreur> validation(WebExchangeBindException e, ServerWebExchange exchange) {
        return reponse(HttpStatus.BAD_REQUEST, e.getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage()).collect(Collectors.joining("; ")), exchange);
    }

    @ExceptionHandler(ServerWebInputException.class)
    ResponseEntity<Erreur> illisible(ServerWebInputException e, ServerWebExchange exchange) {
        return reponse(HttpStatus.BAD_REQUEST, "La requête est illisible, ou une valeur n'a pas le bon format.", exchange);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Erreur> metier(ResponseStatusException e, ServerWebExchange exchange) {
        return reponse(HttpStatus.valueOf(e.getStatusCode().value()), e.getReason(), exchange);
    }

    /** Ingestion arrêté, disjoncteur ouvert, ou Keycloak arrêté : une zone ne se devine pas. */
    @ExceptionHandler({WebClientException.class, CallNotPermittedException.class, OAuth2AuthorizationException.class})
    ResponseEntity<Erreur> indisponible(Exception e, ServerWebExchange exchange) {
        log.warn("Ingestion injoignable : {}", e.getMessage());
        return reponse(HttpStatus.SERVICE_UNAVAILABLE, "Service Ingestion indisponible : la zone ne peut pas être vérifiée.", exchange);
    }

    private static ResponseEntity<Erreur> reponse(HttpStatus statut, String message, ServerWebExchange exchange) {
        return ResponseEntity.status(statut).body(new Erreur(Instant.now(), statut.value(), statut.getReasonPhrase(), message,
                exchange.getRequest().getPath().value()));
    }
}
