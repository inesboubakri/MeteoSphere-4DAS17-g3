package tn.esprit.planificateurdevoyage.repository;

import java.util.List;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import tn.esprit.planificateurdevoyage.domain.TripActivity;

public interface ITripActivityRepository extends Neo4jRepository<TripActivity, String> {
    List<TripActivity> findByStopId(String stopId);
}
