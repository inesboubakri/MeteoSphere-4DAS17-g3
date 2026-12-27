package tn.esprit.ingestion.web.dto;
import jakarta.validation.constraints.*;
public record MonitoredZoneRequestDTO(
 /** Code commun de la zone, choisi à la création seulement. */
 @Pattern(regexp = "[A-Z]{3}", message = "trois lettres majuscules, par exemple TUN") String idZone,
 @NotBlank String nom, @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
 @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude, boolean actif) {}