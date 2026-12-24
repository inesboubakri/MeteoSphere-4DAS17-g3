package tn.esprit.air_et_sante.web.dto;

// Zone (Air & Santé) + prévision de vent (lue dans PREVISION avec OpenFeign)
public record ZoneVentDTO(Long id, String nom, Forecast prevision) {
}
