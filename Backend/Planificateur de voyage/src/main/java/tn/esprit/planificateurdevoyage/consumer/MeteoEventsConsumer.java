package tn.esprit.planificateurdevoyage.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.config.RabbitMQConfig;
import tn.esprit.planificateurdevoyage.service.ITripWeatherService;
import tn.esprit.planificateurdevoyage.web.dto.AirQualityChangedEvent;
import tn.esprit.planificateurdevoyage.web.dto.ForecastUpdatedEvent;
import tn.esprit.planificateurdevoyage.web.dto.VigilanceLevelChangedEvent;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Consommateur asynchrone des événements météo affectant les voyages planifiés :
 * forecast.updated, vigilance.level.changed et air.quality.changed.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MeteoEventsConsumer {

    private final ITripWeatherService tripWeatherService;
    private final JsonMapper jsonMapper;

    @RabbitListener(queues = RabbitMQConfig.FORECAST_QUEUE)
    public void recevoirPrevision(String message) {
        log.info("Événement forecast.updated reçu : {}", message);
        ForecastUpdatedEvent event;
        try {
            event = jsonMapper.readValue(message, ForecastUpdatedEvent.class);
        } catch (JacksonException e) {
            log.warn("forecast.updated ignoré, JSON illisible : {}", e.getOriginalMessage());
            return;
        }
        if (event == null || (event.ville() == null && event.zoneId() == null)) {
            log.info("forecast.updated ignoré : ville et zoneId absents");
            return;
        }
        tripWeatherService.handleForecastUpdated(event);
    }

    @RabbitListener(queues = RabbitMQConfig.VIGILANCE_QUEUE)
    public void recevoirVigilance(String message) {
        log.info("Événement vigilance.level.changed reçu : {}", message);
        VigilanceLevelChangedEvent event;
        try {
            event = jsonMapper.readValue(message, VigilanceLevelChangedEvent.class);
        } catch (JacksonException e) {
            log.warn("vigilance.level.changed ignoré, JSON illisible : {}", e.getOriginalMessage());
            return;
        }
        if (event == null || event.zoneId() == null || event.newLevel() == null) {
            log.info("vigilance.level.changed ignoré : zoneId ou newLevel absent");
            return;
        }
        tripWeatherService.handleVigilanceLevelChanged(event);
    }

    @RabbitListener(queues = RabbitMQConfig.AIR_QUALITY_QUEUE)
    public void recevoirQualiteAir(String message) {
        log.info("Événement air.quality.changed reçu : {}", message);
        AirQualityChangedEvent event;
        try {
            event = jsonMapper.readValue(message, AirQualityChangedEvent.class);
        } catch (JacksonException e) {
            log.warn("air.quality.changed ignoré, JSON illisible : {}", e.getOriginalMessage());
            return;
        }
        if (event == null || (event.zoneId() == null && event.ville() == null) || event.indice() == null) {
            log.info("air.quality.changed ignoré : zone/ville ou indice absent");
            return;
        }
        tripWeatherService.handleAirQualityChanged(event);
    }
}
