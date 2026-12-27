package tn.esprit.stations.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Mono;
import tn.esprit.stations.domain.MaintenanceIntervention;

public interface MaintenanceInterventionRepository extends ReactiveMongoRepository<MaintenanceIntervention, String> {
    Mono<Void> deleteByIdStation(String idStation);
}
