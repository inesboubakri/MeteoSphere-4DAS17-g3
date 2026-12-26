package tn.esprit.planificateurdevoyage.repository;

import java.util.List;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.enums.DestinationType;

public interface IDestinationRepository extends Neo4jRepository<Destination, String> {
    List<Destination> findByType(DestinationType type);
    List<Destination> findByPaysIgnoreCase(String pays);
}
