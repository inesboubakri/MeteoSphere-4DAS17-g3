package tn.esprit.prevision.producer;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.config.RabbitMQConfig;
import tn.esprit.prevision.domain.City;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.web.dto.ForecastUpdatedEvent;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class ForecastProducer {

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    /** Publie forecast.updated en texte JSON (les consommateurs reçoivent un String, comme dans l'atelier). */
    public void publier(Forecast f, String cause) {
        City city = f.getCity();
        String message = jsonMapper.writeValueAsString(new ForecastUpdatedEvent(cause, f.getIdForecast(),
                city == null ? null : city.getIdCity(), city == null ? null : city.getNom(),
                city == null ? null : city.getZoneId(), f.getTypePrevision(), f.getDateCible(),
                f.getTemperatureCorrigee(), f.getVitesseVent(), f.getPrecipitation(), Instant.now()));
        envoyer(RabbitMQConfig.FORECAST_UPDATED, message);
    }

    /** Demande à Ingestion de mesurer la météo maintenant : ses mesures reviennent par measurement.received et corrigent l'import. */
    public void demanderMesures() {
        envoyer(RabbitMQConfig.COLLECTION_REQUEST, "{\"action\":\"START_COLLECTION\",\"demandeur\":\"prevision\"}");
    }

    private void envoyer(String cle, String message) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, cle, message);
            log.info("Notification envoyée à RabbitMQ [{}] : {}", cle, message);
        } catch (AmqpException e) {
            // La prévision est déjà enregistrée : une panne de RabbitMQ ne doit pas faire échouer la requête REST.
            log.error("{} non publié (RabbitMQ indisponible) : {}", cle, message, e);
        }
    }
}
