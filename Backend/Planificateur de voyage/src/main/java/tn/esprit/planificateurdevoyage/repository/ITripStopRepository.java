package tn.esprit.planificateurdevoyage.repository;

import java.util.List;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import tn.esprit.planificateurdevoyage.domain.TripStop;

public interface ITripStopRepository extends Neo4jRepository<TripStop, String> {
    List<TripStop> findByTripIdOrderByOrdreAsc(String tripId);
}
