package tn.esprit.stations.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.client.IngestionClient;
import tn.esprit.stations.client.IngestionClient.Observation;
import tn.esprit.stations.domain.*;
import tn.esprit.stations.repository.*;
import tn.esprit.stations.web.dto.MeasurementRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Remplace les vrais capteurs pour la démonstration. Chaque valeur part de la météo réelle lue dans Ingestion, avec un
 * petit écart local : des valeurs au hasard fausseraient les corrections de Prévisions. Sans Ingestion, il attend.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SimulatorService {

    static final Duration INTERVALLE = Duration.ofMinutes(5);
    private static final Duration AGE_MAX = Duration.ofHours(3);

    /** Champ d'Open-Meteo et écart maximal ajouté. Les polluants ne sont pas simulés : Ingestion ne les mesure pas. */
    private record Source(String champ, double ecart) {
    }

    private static final Map<TypeCapteur, Source> SOURCES = Map.of(
            TypeCapteur.TEMPERATURE, new Source("temperature_2m", 0.5),
            TypeCapteur.HUMIDITE, new Source("relative_humidity_2m", 2),
            TypeCapteur.VENT, new Source("wind_speed_10m", 1.5),
            TypeCapteur.PRESSION, new Source("pressure_msl", 0.4),
            TypeCapteur.PLUIE, new Source("precipitation", 0));

    private final SensorRepository sensors;
    private final StationRepository stations;
    private final IngestionClient ingestion;
    private final MeasurementService measurementService;
    private final JsonMapper jsonMapper;

    /** Une mesure pour chaque capteur simulé qui n'a rien envoyé depuis 5 minutes. Rend le nombre de mesures créées. */
    public Mono<Long> simuler() {
        Instant limite = Instant.now().minus(INTERVALLE);
        return sensors.findAll()
                .filter(s -> s.isSimule() && s.getStatut() != StatutStation.EN_MAINTENANCE && SOURCES.containsKey(s.getType())
                        && (s.getDerniereMesure() == null || s.getDerniereMesure().isBefore(limite)))
                .collectList()
                .flatMap(aFaire -> aFaire.isEmpty() ? Mono.just(0L) : ingestion.dernieresObservations().collectList()
                        .flatMap(meteo -> Flux.fromIterable(aFaire)
                                .concatMap(s -> mesurer(s, meteo)).count()));
    }

    private Mono<Measurement> mesurer(Sensor sensor, List<Observation> meteo) {
        return stations.findById(sensor.getIdStation()).filter(st -> st.getStatut() != StatutStation.EN_MAINTENANCE)
                .flatMap(st -> Mono.justOrEmpty(valeur(sensor.getType(), st.getZoneId().split("-")[0], meteo)))
                .flatMap(v -> measurementService.recevoir(new MeasurementRequest(sensor.getIdSensor(), v, null), null))
                .onErrorResume(e -> {
                    log.warn("Capteur {} non simulé : {}", sensor.getIdSensor(), e.getMessage());
                    return Mono.empty();
                });
    }

    /** null si Ingestion n'a pas de mesure récente de cette zone. */
    Double valeur(TypeCapteur type, String zone, List<Observation> meteo) {
        Source source = SOURCES.get(type);
        return meteo.stream() // de la plus récente à la plus ancienne
                .filter(o -> zone.equals(o.zoneId()) && o.dateReception() != null
                        && o.dateReception().isAfter(Instant.now().minus(AGE_MAX)))
                .map(o -> lire(o.payload(), source.champ())).filter(Objects::nonNull).findFirst()
                .map(v -> v + (source.ecart() == 0 ? 0 : ThreadLocalRandom.current().nextDouble(-source.ecart(), source.ecart())))
                .map(v -> Math.clamp(Math.round(v * 10) / 10.0, type.min, type.max)).orElse(null);
    }

    private Double lire(String payload, String champ) {
        try {
            JsonNode v = jsonMapper.readTree(payload).path("current").path(champ);
            return v.isNumber() ? v.asDouble() : null;
        } catch (JacksonException | IllegalArgumentException e) {
            return null;
        }
    }
}
