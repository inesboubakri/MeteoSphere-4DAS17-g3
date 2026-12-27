package tn.esprit.stations.web.dto;

/** Dernières 24 heures d'un capteur. disponibilite : pourcentage des heures avec au moins une mesure. */
public record SensorStats(String idSensor, Double min, Double max, Double moyenne, long nombre, int disponibilite) {
}
