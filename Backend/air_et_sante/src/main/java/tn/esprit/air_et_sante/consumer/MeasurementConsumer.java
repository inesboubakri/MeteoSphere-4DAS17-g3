package tn.esprit.air_et_sante.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.config.RabbitMQConfig;
import tn.esprit.air_et_sante.service.impl.MesureRecue;
import tn.esprit.air_et_sante.service.impl.VentMesure;
import tn.esprit.air_et_sante.web.dto.MeasurementEvent;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class MeasurementConsumer {

    private final JsonMapper jsonMapper;
    private final MesureRecue mesureRecue;
    private final VentMesure ventMesure;

    @RabbitListener(queues = RabbitMQConfig.MEASUREMENT_QUEUE)
    public void recevoirNotification(String message) {
        log.info("Nouvelle mesure reçue : {}", message);
        try {
            MeasurementEvent event = jsonMapper.readValue(message, MeasurementEvent.class);
            if (event != null) {
                ventMesure.retenir(event);
                mesureRecue.enregistrer(event);
            }
        } catch (JacksonException e) {
            log.warn("measurement.received ignoré, JSON illisible : {}", e.getOriginalMessage());
        }
    }
}
