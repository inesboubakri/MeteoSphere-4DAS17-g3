package tn.esprit.air_et_sante.web.dto;

// Copie du JSON renvoyé par le microservice Prévisions (ce n'est pas une entité JPA)
public record City(Long idCity, String nom, Double latitude, Double longitude) {
}
