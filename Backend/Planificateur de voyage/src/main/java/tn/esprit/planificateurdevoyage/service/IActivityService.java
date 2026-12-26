package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.Activity;
import tn.esprit.planificateurdevoyage.domain.enums.ActivityType;

public interface IActivityService {
    List<Activity> findAll();
    List<Activity> findByType(ActivityType type);
    Activity findById(String id);
    Activity create(Activity activity);
    Activity update(String id, Activity activity);
    void deleteById(String id);
}
