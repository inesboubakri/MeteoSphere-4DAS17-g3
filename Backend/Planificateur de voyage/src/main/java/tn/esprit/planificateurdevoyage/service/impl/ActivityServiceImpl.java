package tn.esprit.planificateurdevoyage.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.Activity;
import tn.esprit.planificateurdevoyage.domain.enums.ActivityType;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.IActivityRepository;
import tn.esprit.planificateurdevoyage.service.IActivityService;

@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements IActivityService {

    private final IActivityRepository activityRepository;

    @Override
    public List<Activity> findAll() {
        return activityRepository.findAll();
    }

    @Override
    public List<Activity> findByType(ActivityType type) {
        return activityRepository.findByType(type);
    }

    @Override
    public Activity findById(String id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activité introuvable : " + id));
    }

    @Override
    public Activity create(Activity activity) {
        if (activity.getNom() == null || activity.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de l'activité est obligatoire");
        }
        activity.setId(null);
        return activityRepository.save(activity);
    }

    @Override
    public Activity update(String id, Activity activity) {
        Activity existing = findById(id);
        existing.setNom(activity.getNom());
        existing.setType(activity.getType());
        existing.setTemperatureMinIdeale(activity.getTemperatureMinIdeale());
        existing.setTemperatureMaxIdeale(activity.getTemperatureMaxIdeale());
        existing.setVentMax(activity.getVentMax());
        existing.setPluieMax(activity.getPluieMax());
        existing.setDescription(activity.getDescription());
        return activityRepository.save(existing);
    }

    @Override
    public void deleteById(String id) {
        findById(id);
        activityRepository.deleteById(id);
    }
}
