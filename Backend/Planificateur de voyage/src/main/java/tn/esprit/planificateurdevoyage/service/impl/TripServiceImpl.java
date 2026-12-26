package tn.esprit.planificateurdevoyage.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.enums.TripStatus;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.ITripAlertRepository;
import tn.esprit.planificateurdevoyage.repository.ITripRepository;
import tn.esprit.planificateurdevoyage.service.ITripService;

@Service
@RequiredArgsConstructor
public class TripServiceImpl implements ITripService {

    private final ITripRepository tripRepository;
    private final ITripAlertRepository tripAlertRepository;

    @Override
    public List<Trip> findAll() {
        return tripRepository.findAll();
    }

    @Override
    public List<Trip> findByUserId(String userId) {
        return tripRepository.findByUserId(userId);
    }

    @Override
    public List<Trip> findByStatut(TripStatus statut) {
        return tripRepository.findByStatut(statut);
    }

    @Override
    public Trip findById(String id) {
        return tripRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Voyage introuvable : " + id));
    }

    @Override
    public Trip create(Trip trip) {
        if (trip.getTitre() == null || trip.getTitre().isBlank()) {
            throw new IllegalArgumentException("Le titre du voyage est obligatoire");
        }
        if (trip.getDateDebut() != null && trip.getDateFin() != null
                && trip.getDateFin().isBefore(trip.getDateDebut())) {
            throw new IllegalArgumentException("La date de fin doit être postérieure à la date de début");
        }
        trip.setId(null);
        if (trip.getStatut() == null) {
            trip.setStatut(TripStatus.BROUILLON);
        }
        return tripRepository.save(trip);
    }

    @Override
    public Trip update(String id, Trip trip) {
        Trip existing = findById(id);
        existing.setUserId(trip.getUserId());
        existing.setTitre(trip.getTitre());
        existing.setDateDebut(trip.getDateDebut());
        existing.setDateFin(trip.getDateFin());
        existing.setStatut(trip.getStatut());
        existing.setNbVoyageurs(trip.getNbVoyageurs());
        existing.setScoreMeteo(trip.getScoreMeteo());
        return tripRepository.save(existing);
    }

    @Override
    public void deleteById(String id) {
        findById(id);
        tripAlertRepository.deleteByTripId(id);
        tripRepository.deleteById(id);
    }
}
