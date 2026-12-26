package tn.esprit.planificateurdevoyage.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import tn.esprit.planificateurdevoyage.domain.TripAlert;

public interface ITripAlertRepository extends Neo4jRepository<TripAlert, String> {
    List<TripAlert> findTop20ByUserIdOrderByDateDesc(String userId);
    List<TripAlert> findByUserIdAndLueFalse(String userId);
    Optional<TripAlert> findFirstByTripIdAndTypeAlerteAndLueFalse(String tripId, String typeAlerte);
    void deleteByTripId(String tripId);
}
