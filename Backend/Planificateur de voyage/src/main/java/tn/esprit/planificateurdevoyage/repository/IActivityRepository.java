package tn.esprit.planificateurdevoyage.repository;

import java.util.List;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import tn.esprit.planificateurdevoyage.domain.Activity;
import tn.esprit.planificateurdevoyage.domain.enums.ActivityType;

public interface IActivityRepository extends Neo4jRepository<Activity, String> {
    List<Activity> findByType(ActivityType type);
}
