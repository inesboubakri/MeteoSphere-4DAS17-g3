package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.TripStop;

public interface ITripStopService {
    List<TripStop> findAll();
    List<TripStop> findByTripId(String tripId);
    TripStop findById(String id);
    TripStop create(TripStop tripStop);
    TripStop update(String id, TripStop tripStop);
    void deleteById(String id);
}
