package tn.esprit.planificateurdevoyage.repository;

import java.util.List;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import tn.esprit.planificateurdevoyage.domain.PackingItem;

public interface IPackingItemRepository extends Neo4jRepository<PackingItem, String> {
    List<PackingItem> findByTripId(String tripId);
}
