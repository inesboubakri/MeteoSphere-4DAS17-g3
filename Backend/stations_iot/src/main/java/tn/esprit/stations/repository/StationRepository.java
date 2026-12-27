package tn.esprit.stations.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import tn.esprit.stations.domain.Station;

public interface StationRepository extends ReactiveMongoRepository<Station, String> {
}
