package tn.esprit.planificateurdevoyage.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.TripStop;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.IDestinationRepository;
import tn.esprit.planificateurdevoyage.repository.ITripRepository;
import tn.esprit.planificateurdevoyage.repository.ITripStopRepository;
import tn.esprit.planificateurdevoyage.service.ITripStopService;

@Service
@RequiredArgsConstructor
public class TripStopServiceImpl implements ITripStopService {

    private final ITripStopRepository tripStopRepository;
    private final ITripRepository tripRepository;
    private final IDestinationRepository destinationRepository;

    @Override
    public List<TripStop> findAll() {
        return tripStopRepository.findAll();
    }

    @Override
    public List<TripStop> findByTripId(String tripId) {
        return tripStopRepository.findByTripIdOrderByOrdreAsc(tripId);
    }

    @Override
    public TripStop findById(String id) {
        return tripStopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Étape de voyage introuvable : " + id));
    }

    @Override
    public TripStop create(TripStop tripStop) {
        tripStop.setId(null);
        resolveRelations(tripStop);
        return tripStopRepository.save(tripStop);
    }

    @Override
    public TripStop update(String id, TripStop tripStop) {
        TripStop existing = findById(id);
        existing.setArrivee(tripStop.getArrivee());
        existing.setDepart(tripStop.getDepart());
        existing.setOrdre(tripStop.getOrdre());
        if (tripStop.getTrip() != null && tripStop.getTrip().getId() != null) {
            Trip trip = tripRepository.findById(tripStop.getTrip().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Voyage introuvable : " + tripStop.getTrip().getId()));
            existing.setTrip(trip);
        }
        if (tripStop.getDestination() != null && tripStop.getDestination().getId() != null) {
            Destination dest = destinationRepository.findById(tripStop.getDestination().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Destination introuvable : " + tripStop.getDestination().getId()));
            existing.setDestination(dest);
        }
        return tripStopRepository.save(existing);
    }

    @Override
    public void deleteById(String id) {
        findById(id);
        tripStopRepository.deleteById(id);
    }

    private void resolveRelations(TripStop tripStop) {
        if (tripStop.getTrip() != null && tripStop.getTrip().getId() != null) {
            Trip trip = tripRepository.findById(tripStop.getTrip().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Voyage introuvable : " + tripStop.getTrip().getId()));
            tripStop.setTrip(trip);
        }
        if (tripStop.getDestination() != null && tripStop.getDestination().getId() != null) {
            Destination dest = destinationRepository.findById(tripStop.getDestination().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Destination introuvable : " + tripStop.getDestination().getId()));
            tripStop.setDestination(dest);
        }
    }
}
