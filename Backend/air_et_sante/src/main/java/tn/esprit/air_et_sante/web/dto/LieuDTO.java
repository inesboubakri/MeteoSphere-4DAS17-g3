package tn.esprit.air_et_sante.web.dto;

/** Vrai lieu proposé pendant la saisie du nom d'une zone. */
public record LieuDTO(String nom, String region, String pays, double latitude, double longitude) {
}
