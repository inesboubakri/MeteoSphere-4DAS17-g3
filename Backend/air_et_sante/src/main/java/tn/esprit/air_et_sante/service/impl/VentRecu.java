package tn.esprit.air_et_sante.service.impl;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.web.dto.City;
import tn.esprit.air_et_sante.web.dto.Forecast;
import tn.esprit.air_et_sante.web.dto.ForecastUpdatedEvent;

/**
 * Dernier vent reçu de chaque ville par RabbitMQ (forecast.updated). Il sert quand Prévisions ne répond plus :
 * la fiche d'une zone garde son vent, qui disperse la pollution.
 */
// ponytail: en mémoire seulement ; Prévisions republie chaque ville toutes les heures
@Component
public class VentRecu {

    private static final Duration VALIDITE = Duration.ofHours(3);
    private final Map<String, ForecastUpdatedEvent> vents = new ConcurrentHashMap<>();

    /** Ignore une prévision sans vent, sans ville, ou qui ne concerne pas les heures actuelles. */
    public void retenir(ForecastUpdatedEvent e) {
        if (e.ville() != null && e.vitesseVent() != null && estActuelle(e)) {
            vents.put(Textes.simplifier(e.ville()), e);
        }
    }

    /** Vent de cette ville, ou null si rien de récent n'a été reçu. */
    public Forecast lire(String ville) {
        ForecastUpdatedEvent e = vents.get(Textes.simplifier(ville));
        return e == null || !estActuelle(e) ? null
                : new Forecast(e.idForecast(), e.dateCible(), e.vitesseVent(), new City(e.cityId(), e.ville(), null, null));
    }

    private static boolean estActuelle(ForecastUpdatedEvent e) {
        return e.dateCible() != null && Duration.between(e.dateCible(), LocalDateTime.now(ZoneId.systemDefault())).abs()
                .compareTo(VALIDITE) <= 0;
    }
}
