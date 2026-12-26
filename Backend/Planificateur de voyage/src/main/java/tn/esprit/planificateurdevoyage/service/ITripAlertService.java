package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.TripAlert;
import tn.esprit.planificateurdevoyage.web.dto.TripWeatherAlertEvent;

public interface ITripAlertService {
    /** Enregistre l'alerte pour le site, puis publie trip.weather.alert pour les autres microservices. */
    void alerter(TripWeatherAlertEvent event);
    List<TripAlert> findByUserId(String userId);
    void marquerLues(String userId);
}
