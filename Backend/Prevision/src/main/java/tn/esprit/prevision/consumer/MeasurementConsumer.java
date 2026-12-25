package tn.esprit.prevision.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.config.RabbitMQConfig;
import tn.esprit.prevision.service.IForecastCorrectionService;
import tn.esprit.prevision.web.dto.MeasurementEvent;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class MeasurementConsumer {

    private final IForecastCorrectionService correctionService;
    private final JsonMapper jsonMapper;

    @RabbitListener(queues = RabbitMQConfig.MEASUREMENT_QUEUE)
    public void recevoirMesure(String message) {
        log.info("Nouvelle mesure reçue : {}", message);
        MeasurementEvent mesure;
        try {
            mesure = jsonMapper.readValue(message, MeasurementEvent.class);
        } catch (JacksonException e) {
            log.warn("Mesure ignorée, JSON illisible : {}", e.getOriginalMessage());
            return;
        }
        if (mesure == null || !"temperature".equalsIgnoreCase(mesure.type()) || mesure.zoneId() == null
                || mesure.value() == null || mesure.timestamp() == null) {
            log.info("Mesure ignorée : seules les températures complètes corrigent les prévisions");
            return;
        }
        correctionService.appliquerMesure(mesure.zoneId(), mesure.value(), mesure.timestamp());
    }
}
