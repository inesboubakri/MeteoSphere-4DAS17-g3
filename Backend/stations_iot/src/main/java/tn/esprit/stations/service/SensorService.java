package tn.esprit.stations.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.domain.*;
import tn.esprit.stations.repository.*;
import tn.esprit.stations.web.dto.SensorRequest;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Capteurs, et leur état : c'est ici qu'une panne est notée. */
@Service
@RequiredArgsConstructor
public class SensorService {

    static final Duration SILENCE = Duration.ofMinutes(30);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm").withZone(ZoneId.systemDefault());

    private final SensorRepository sensors;
    private final StationRepository stations;
    private final MeasurementRepository measurements;

    public Flux<Sensor> lister(String idStation) {
        return idStation == null ? sensors.findAll() : sensors.findByIdStation(idStation);
    }

    public Mono<Sensor> trouver(String id) {
        return sensors.findById(id).switchIfEmpty(StationService.introuvable("Capteur", id));
    }

    public Mono<Sensor> creer(SensorRequest r) {
        return enregistrer(new Sensor(), r);
    }

    public Mono<Sensor> modifier(String id, SensorRequest r) {
        return trouver(id).flatMap(s -> (s.getType() == r.type() ? Mono.just(false) : measurements.existsByIdSensor(id))
                .flatMap(dejaMesure -> dejaMesure
                        ? Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "Ce capteur a déjà des mesures : son type ne peut plus changer."))
                        : enregistrer(s, r)));
    }

    private Mono<Sensor> enregistrer(Sensor s, SensorRequest r) {
        return stations.findById(r.idStation())
                .switchIfEmpty(Mono.error(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Station introuvable : " + r.idStation())))
                .flatMap(station -> {
                    if (s.getStatut() != r.statut()) {
                        s.setPanne(null); // l'admin a changé l'état lui-même
                    }
                    s.setIdStation(r.idStation());
                    s.setType(r.type());
                    s.setUnite(r.type().unite);
                    s.setStatut(r.statut());
                    s.setSimule(r.simule());
                    return sensors.save(s);
                });
    }

    public Mono<Void> supprimer(String id) {
        return trouver(id).then(measurements.deleteByIdSensor(id)).then(sensors.deleteById(id));
    }

    /** panne vide : le capteur fonctionne. L'état de sa station suit. */
    Mono<Sensor> noterEtat(Sensor s, String panne) {
        s.setPanne(panne);
        s.setStatut(panne == null ? StatutStation.EN_LIGNE : StatutStation.HORS_LIGNE);
        return sensors.save(s).flatMap(enregistre -> actualiserStation(s.getIdStation()).thenReturn(enregistre));
    }

    /** Une station est en ligne si au moins un capteur l'est. « En maintenance » reste décidé par l'admin. */
    private Mono<Void> actualiserStation(String idStation) {
        return stations.findById(idStation).filter(s -> s.getStatut() != StatutStation.EN_MAINTENANCE)
                .flatMap(station -> sensors.findByIdStation(idStation).any(c -> c.getStatut() == StatutStation.EN_LIGNE)
                        .map(enLigne -> enLigne ? StatutStation.EN_LIGNE : StatutStation.HORS_LIGNE)
                        .filter(statut -> statut != station.getStatut())
                        .flatMap(statut -> {
                            station.setStatut(statut);
                            return stations.save(station);
                        })).then();
    }

    /** Capteurs en ligne sans mesure depuis 30 minutes : ils passent hors ligne. */
    public Mono<Long> signalerSilencieux() {
        Instant limite = Instant.now().minus(SILENCE);
        return sensors.findAll()
                .filter(s -> s.getStatut() == StatutStation.EN_LIGNE
                        && (s.getDerniereMesure() == null || s.getDerniereMesure().isBefore(limite)))
                .concatMap(s -> noterEtat(s, s.getDerniereMesure() == null ? "Aucune mesure reçue"
                        : "Silencieux depuis le " + DATE.format(s.getDerniereMesure())))
                .count();
    }
}
