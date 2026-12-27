package tn.esprit.stations.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.domain.Measurement;

import java.time.Instant;

public interface MeasurementRepository extends ReactiveMongoRepository<Measurement, String> {
    Flux<Measurement> findByTimestampAfterOrderByTimestampDesc(Instant depuis, Limit limit);
    Flux<Measurement> findByIdStationAndTimestampAfterOrderByTimestampDesc(String idStation, Instant depuis, Limit limit);
    Flux<Measurement> findByIdSensorAndTimestampAfterOrderByTimestampDesc(String idSensor, Instant depuis, Limit limit);
    Mono<Boolean> existsByIdSensor(String idSensor);
    Mono<Void> deleteByIdSensor(String idSensor);
    Mono<Void> deleteByIdStation(String idStation);
}
