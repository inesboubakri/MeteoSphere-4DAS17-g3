package tn.esprit.ingestion.web.dto;
import java.time.Instant;
public record ErrorResponseDTO(Instant timestamp, int status, String error, String message, String path) {}