package tn.esprit.stations.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.client.IngestionClient;
import tn.esprit.stations.domain.*;
import tn.esprit.stations.repository.*;
import tn.esprit.stations.web.dto.SensorStats;
import tn.esprit.stations.web.dto.StationRequest;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.DoubleSummaryStatistics;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StationService {

    private final StationRepository stations;
    private final SensorRepository sensors;
    private final MeasurementRepository measurements;
    private final MaintenanceInterventionRepository interventions;
    private final IngestionClient ingestion;

    public Flux<Station> lister(String zoneId, StatutStation statut) {
        return stations.findAll()
                .filter(s -> zoneId == null || s.getZoneId().startsWith(zoneId))
                .filter(s -> statut == null || s.getStatut() == statut);
    }

    public Mono<Station> trouver(String id) {
        return stations.findById(id).switchIfEmpty(introuvable("Station", id));
    }

    public Mono<Station> creer(StationRequest r) {
        return verifierZone(r.zoneId()).then(Mono.defer(() -> stations.save(remplir(new Station(), r))));
    }

    /** Ingestion n'est appelé que si la zone change : ses pannes ne bloquent pas les autres modifications. */
    public Mono<Station> modifier(String id, StationRequest r) {
        return trouver(id).flatMap(s -> (r.zoneId().equals(s.getZoneId()) ? Mono.<Void>empty() : verifierZone(r.zoneId()))
                .then(Mono.defer(() -> stations.save(remplir(s, r)))));
    }

    public Mono<Void> supprimer(String id) {
        return trouver(id).then(measurements.deleteByIdStation(id)).then(interventions.deleteByIdStation(id))
                .thenMany(sensors.findByIdStation(id)).flatMap(sensors::delete).then(stations.deleteById(id));
    }

    /** Minimum, maximum, moyenne et disponibilité de chaque capteur sur 24 heures. */
    public Flux<SensorStats> statistiques(String id) {
        Instant hier = Instant.now().minus(Duration.ofHours(24));
        return trouver(id).thenMany(sensors.findByIdStation(id)).flatMapSequential(capteur ->
                measurements.findByIdSensorAndTimestampAfterOrderByTimestampDesc(capteur.getIdSensor(), hier, MeasurementService.sansLimite())
                        .collectList().map(liste -> calculer(capteur.getIdSensor(), liste)));
    }

    static SensorStats calculer(String idSensor, List<Measurement> liste) {
        if (liste.isEmpty()) {
            return new SensorStats(idSensor, null, null, null, 0, 0);
        }
        DoubleSummaryStatistics s = liste.stream().mapToDouble(Measurement::getValeur).summaryStatistics();
        long heures = liste.stream().map(m -> m.getTimestamp().truncatedTo(ChronoUnit.HOURS)).distinct().count();
        return new SensorStats(idSensor, s.getMin(), s.getMax(), Math.round(s.getAverage() * 10) / 10.0, s.getCount(),
                (int) Math.min(100, Math.round(heures * 100.0 / 24)));
    }

    private Mono<Void> verifierZone(String zoneId) {
        return ingestion.zone(zoneId).switchIfEmpty(zoneInconnue(zoneId))
                .onErrorResume(WebClientResponseException.NotFound.class, e -> zoneInconnue(zoneId)).then();
    }

    private static Mono<IngestionClient.Zone> zoneInconnue(String zoneId) {
        return Mono.error(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La zone " + zoneId + " n'existe pas dans Ingestion."));
    }

    private static Station remplir(Station s, StationRequest r) {
        s.setNom(r.nom());
        s.setLatitude(r.latitude());
        s.setLongitude(r.longitude());
        s.setZoneId(r.zoneId());
        s.setStatut(r.statut());
        return s;
    }

    static <T> Mono<T> introuvable(String quoi, String id) {
        return Mono.error(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, quoi + " introuvable : " + id));
    }
}
