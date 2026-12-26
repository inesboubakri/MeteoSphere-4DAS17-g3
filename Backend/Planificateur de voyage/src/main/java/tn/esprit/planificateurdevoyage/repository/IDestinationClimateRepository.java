package tn.esprit.planificateurdevoyage.repository;

import java.util.List;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;

public interface IDestinationClimateRepository extends Neo4jRepository<DestinationClimate, String> {
    List<DestinationClimate> findByDestinationIdOrderByMoisAsc(String destinationId);
}
