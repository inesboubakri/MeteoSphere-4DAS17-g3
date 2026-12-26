package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.enums.TripStatus;

public interface ITripService {
    List<Trip> findAll();
    List<Trip> findByUserId(String userId);
    List<Trip> findByStatut(TripStatus statut);
    Trip findById(String id);
    Trip create(Trip trip);
    Trip update(String id, Trip trip);
    void deleteById(String id);
}
