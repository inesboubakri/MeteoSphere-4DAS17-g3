package tn.esprit.planificateurdevoyage.repository;

import java.util.List;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.enums.TripStatus;

public interface ITripRepository extends Neo4jRepository<Trip, String> {
    List<Trip> findByUserId(String userId);
    List<Trip> findByStatut(TripStatus statut);
}
