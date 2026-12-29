package tn.esprit.air_et_sante.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.web.dto.MeasurementEvent;
import tn.esprit.air_et_sante.web.dto.ZoneVentDTO.Mesure;

/**
 * Dernier vent mesuré dans chaque zone, reçu par RabbitMQ (measurement.received, type wind_speed).
 * Le vent disperse la pollution : la fiche d'une zone le montre à côté du vent prévu.
 */
// ponytail: en mémoire seulement ; Ingestion remesure chaque zone toutes les 30 minutes
@Component
public class VentMesure {

    private static final Duration VALIDITE = Duration.ofHours(3);

    /** Code de la zone (« TUN », « TUN-01 ») → dernière mesure. */
    private final Map<String, Mesure> vents = new ConcurrentHashMap<>();

    /** Les autres mesures (température, polluants…) ne sont pas du vent : rien à garder. */
    public void retenir(MeasurementEvent m) {
        if ("wind_speed".equalsIgnoreCase(m.type()) && m.zoneId() != null && m.timestamp() != null
                && m.value() != null && m.value() >= 0) {
            vents.merge(m.zoneId(), new Mesure(m.value(), m.timestamp()),
                    (ancienne, nouvelle) -> nouvelle.date().isBefore(ancienne.date()) ? ancienne : nouvelle);
        }
    }

    /** Vent le plus récent de cette zone, ou null si rien n'a été mesuré depuis 3 heures. */
    public Mesure lire(String nomZone) {
        return vents.entrySet().stream().filter(e -> MesureRecue.memeZone(nomZone, e.getKey())).map(Map.Entry::getValue)
                .filter(v -> Duration.between(v.date(), Instant.now()).abs().compareTo(VALIDITE) <= 0)
                .max(Comparator.comparing(Mesure::date)).orElse(null);
    }
}
