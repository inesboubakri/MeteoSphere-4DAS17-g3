package tn.esprit.stations.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import tn.esprit.stations.domain.Sensor;

public interface SensorRepository extends ReactiveMongoRepository<Sensor, String> {
    Flux<Sensor> findByIdStation(String idStation);
}
