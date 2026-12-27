package tn.esprit.stations.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.domain.*;
import tn.esprit.stations.messaging.MeasurementPublisher;
import tn.esprit.stations.repository.*;
import tn.esprit.stations.web.dto.MeasurementRequest;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Le chemin d'une mesure : contrôler, enregistrer, chercher une panne, puis prévenir les autres services. */
@Service
@RequiredArgsConstructor
public class MeasurementService {

    private static final int MAX_LIGNES = 500;

    private final MeasurementRepository measurements;
    private final StationRepository stations;
    private final SensorService sensorService;
    private final MeasurementPublisher publisher;

    /** Nombre de valeurs identiques à la suite qui trahissent un capteur bloqué. */
    @Value("${stations.panne.repetitions:10}")
    private int repetitions;

    static Limit sansLimite() {
        return Limit.unlimited();
    }

    public Flux<Measurement> lister(String idSensor, String idStation, Instant depuis) {
        Instant debut = depuis == null ? Instant.EPOCH : depuis;
        Limit limite = Limit.of(MAX_LIGNES);
        if (idSensor != null) return measurements.findByIdSensorAndTimestampAfterOrderByTimestampDesc(idSensor, debut, limite);
        if (idStation != null) return measurements.findByIdStationAndTimestampAfterOrderByTimestampDesc(idStation, debut, limite);
        return measurements.findByTimestampAfterOrderByTimestampDesc(debut, limite);
    }

    /** idStation : station annoncée par le topic MQTT, ou null en HTTP. */
    public Mono<Measurement> recevoir(MeasurementRequest r, String idStation) {
        if (r.idSensor() == null || r.valeur() == null) {
            return refuser(HttpStatus.BAD_REQUEST, "idSensor et valeur sont obligatoires.");
        }
        Instant maintenant = Instant.now();
        Instant date = r.timestamp() == null ? maintenant : r.timestamp();
        if (date.isAfter(maintenant.plusSeconds(300)) || date.isBefore(maintenant.minus(Duration.ofHours(24)))) {
            return refuser(HttpStatus.BAD_REQUEST, "La date de la mesure est dans le futur ou date de plus de 24 heures.");
        }
        return sensorService.trouver(r.idSensor()).flatMap(sensor -> stations.findById(sensor.getIdStation())
                .switchIfEmpty(StationService.introuvable("Station", sensor.getIdStation()))
                .flatMap(station -> {
                    if (idStation != null && !idStation.equals(station.getIdStation())) {
                        return refuser(HttpStatus.BAD_REQUEST, "Le capteur " + sensor.getIdSensor() + " n'appartient pas à la station " + idStation + ".");
                    }
                    if (sensor.getStatut() == StatutStation.EN_MAINTENANCE || station.getStatut() == StatutStation.EN_MAINTENANCE) {
                        return refuser(HttpStatus.CONFLICT, "Capteur en maintenance : la mesure est refusée.");
                    }
                    TypeCapteur type = sensor.getType();
                    if (!type.plausible(r.valeur())) {
                        String panne = "Valeur impossible : " + r.valeur() + " " + type.unite;
                        return sensorService.noterEtat(sensor, panne).then(refuser(HttpStatus.BAD_REQUEST, panne
                                + " (de " + type.min + " à " + type.max + ")"));
                    }
                    return enregistrer(station, sensor, r.valeur(), date);
                }));
    }

    private Mono<Measurement> enregistrer(Station station, Sensor sensor, double valeur, Instant date) {
        Measurement mesure = Measurement.builder().idSensor(sensor.getIdSensor()).idStation(station.getIdStation())
                .valeur(valeur).unite(sensor.getType().unite).timestamp(date).build();
        return measurements.save(mesure).flatMap(m -> measurements
                .findByIdSensorAndTimestampAfterOrderByTimestampDesc(sensor.getIdSensor(), Instant.EPOCH, Limit.of(repetitions)).collectList()
                .flatMap(dernieres -> {
                    boolean bloque = bloque(sensor.getType(), dernieres, repetitions);
                    if (sensor.getDerniereMesure() == null || date.isAfter(sensor.getDerniereMesure())) {
                        sensor.setDerniereMesure(date);
                    }
                    return sensorService.noterEtat(sensor, bloque ? "Valeur bloquée à " + valeur + " " + sensor.getType().unite : null)
                            // un capteur bloqué fausserait les prévisions et la vigilance
                            .then(bloque ? Mono.empty() : publisher.publier(station, sensor, m));
                }).thenReturn(m));
    }

    /** La pluie est exclue : 0 mm pendant des jours est normal. */
    static boolean bloque(TypeCapteur type, List<Measurement> dernieres, int repetitions) {
        return type != TypeCapteur.PLUIE && dernieres.size() >= repetitions
                && dernieres.stream().map(Measurement::getValeur).distinct().count() == 1;
    }

    /** Correction par l'admin. Elle n'est pas renvoyée aux autres services : ils ont déjà utilisé la mesure. */
    public Mono<Measurement> corriger(String id, double valeur) {
        return measurements.findById(id).switchIfEmpty(StationService.introuvable("Mesure", id))
                .flatMap(m -> sensorService.trouver(m.getIdSensor()).flatMap(sensor -> {
                    if (!sensor.getType().plausible(valeur)) {
                        return refuser(HttpStatus.BAD_REQUEST, "Valeur impossible : " + valeur + " " + sensor.getType().unite);
                    }
                    m.setValeur(valeur);
                    return measurements.save(m);
                }));
    }

    public Mono<Void> supprimer(String id) {
        return measurements.findById(id).switchIfEmpty(StationService.introuvable("Mesure", id)).flatMap(measurements::delete);
    }

    private static <T> Mono<T> refuser(HttpStatus statut, String message) {
        return Mono.error(new ResponseStatusException(statut, message));
    }
}
