package tn.esprit.ingestion.exception;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.web.dto.ErrorResponseDTO;
import java.time.Instant;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> notFound(ResourceNotFoundException ex, HttpServletRequest req) {
        return response(HttpStatus.NOT_FOUND, ex.getMessage(), req);
    }
    @ExceptionHandler({BadRequestException.class, ConstraintViolationException.class})
    public ResponseEntity<ErrorResponseDTO> badRequest(Exception ex, HttpServletRequest req) {
        return response(HttpStatus.BAD_REQUEST, ex.getMessage(), req);
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> validation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " : " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return response(HttpStatus.BAD_REQUEST, message, req);
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> unreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return response(HttpStatus.BAD_REQUEST, "Le corps de la requête est illisible.", req);
    }
    /** Air & Santé est arrêté, ou le disjoncteur est ouvert. */
    @ExceptionHandler({FeignException.class, CallNotPermittedException.class})
    public ResponseEntity<ErrorResponseDTO> unavailable(Exception ex, HttpServletRequest req) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, "Service Air & Santé indisponible.", req);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> internal(Exception ex, HttpServletRequest req) {
        if (ex instanceof ErrorResponse erreur) { // adresse inconnue, méthode non permise...
            return response(HttpStatus.valueOf(erreur.getStatusCode().value()), ex.getMessage(), req);
        }
        log.error("Erreur sur {}", req.getRequestURI(), ex);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.", req);
    }
    private ResponseEntity<ErrorResponseDTO> response(HttpStatus status, String message, HttpServletRequest req) {
        return ResponseEntity.status(status).body(new ErrorResponseDTO(
                Instant.now(), status.value(), status.getReasonPhrase(), message, req.getRequestURI()));
    }
}
