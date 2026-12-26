package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.TripActivity;

public interface ITripActivityService {
    List<TripActivity> findAll();
    List<TripActivity> findByStopId(String stopId);
    TripActivity findById(String id);
    TripActivity create(TripActivity tripActivity);
    TripActivity update(String id, TripActivity tripActivity);
    void deleteById(String id);
}
