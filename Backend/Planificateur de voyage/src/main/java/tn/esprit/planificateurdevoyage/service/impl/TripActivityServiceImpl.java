package tn.esprit.planificateurdevoyage.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.Activity;
import tn.esprit.planificateurdevoyage.domain.TripActivity;
import tn.esprit.planificateurdevoyage.domain.TripStop;
import tn.esprit.planificateurdevoyage.domain.enums.TripActivityStatus;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.IActivityRepository;
import tn.esprit.planificateurdevoyage.repository.ITripActivityRepository;
import tn.esprit.planificateurdevoyage.repository.ITripStopRepository;
import tn.esprit.planificateurdevoyage.service.ITripActivityService;

@Service
@RequiredArgsConstructor
public class TripActivityServiceImpl implements ITripActivityService {

    private final ITripActivityRepository tripActivityRepository;
    private final ITripStopRepository tripStopRepository;
    private final IActivityRepository activityRepository;

    @Override
    public List<TripActivity> findAll() {
        return tripActivityRepository.findAll();
    }

    @Override
    public List<TripActivity> findByStopId(String stopId) {
        return tripActivityRepository.findByStopId(stopId);
    }

    @Override
    public TripActivity findById(String id) {
        return tripActivityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activité planifiée introuvable : " + id));
    }

    @Override
    public TripActivity create(TripActivity tripActivity) {
        tripActivity.setId(null);
        if (tripActivity.getStatut() == null) {
            tripActivity.setStatut(TripActivityStatus.PLANIFIEE);
        }
        resolveRelations(tripActivity);
        return tripActivityRepository.save(tripActivity);
    }

    @Override
    public TripActivity update(String id, TripActivity tripActivity) {
        TripActivity existing = findById(id);
        existing.setJour(tripActivity.getJour());
        existing.setHeure(tripActivity.getHeure());
        existing.setStatut(tripActivity.getStatut());
        if (tripActivity.getStop() != null && tripActivity.getStop().getId() != null) {
            TripStop stop = tripStopRepository.findById(tripActivity.getStop().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Étape introuvable : " + tripActivity.getStop().getId()));
            existing.setStop(stop);
        }
        if (tripActivity.getActivity() != null && tripActivity.getActivity().getId() != null) {
            Activity act = activityRepository.findById(tripActivity.getActivity().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Activité introuvable : " + tripActivity.getActivity().getId()));
            existing.setActivity(act);
        }
        if (tripActivity.getAlternativePluie() != null && tripActivity.getAlternativePluie().getId() != null) {
            Activity alt = activityRepository.findById(tripActivity.getAlternativePluie().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Activité alternative introuvable : " + tripActivity.getAlternativePluie().getId()));
            existing.setAlternativePluie(alt);
        }
        return tripActivityRepository.save(existing);
    }

    @Override
    public void deleteById(String id) {
        findById(id);
        tripActivityRepository.deleteById(id);
    }

    private void resolveRelations(TripActivity tripActivity) {
        if (tripActivity.getStop() != null && tripActivity.getStop().getId() != null) {
            TripStop stop = tripStopRepository.findById(tripActivity.getStop().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Étape introuvable : " + tripActivity.getStop().getId()));
            tripActivity.setStop(stop);
        }
        if (tripActivity.getActivity() != null && tripActivity.getActivity().getId() != null) {
            Activity act = activityRepository.findById(tripActivity.getActivity().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Activité introuvable : " + tripActivity.getActivity().getId()));
            tripActivity.setActivity(act);
        }
        if (tripActivity.getAlternativePluie() != null && tripActivity.getAlternativePluie().getId() != null) {
            Activity alt = activityRepository.findById(tripActivity.getAlternativePluie().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Activité alternative introuvable : " + tripActivity.getAlternativePluie().getId()));
            tripActivity.setAlternativePluie(alt);
        }
    }
}
