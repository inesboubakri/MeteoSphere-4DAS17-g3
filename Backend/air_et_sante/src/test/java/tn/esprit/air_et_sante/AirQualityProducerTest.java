package tn.esprit.air_et_sante;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.producer.AirQualityProducer;
import tn.esprit.air_et_sante.web.dto.ChangementQualiteEvent;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AirQualityProducerTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final AirQualityProducer producer = new AirQualityProducer(rabbitTemplate, jsonMapper);
    private final ChangementQualiteEvent evenement = new ChangementQualiteEvent(1L, "Tunis", "PM2.5", 80.0, "µg/m3",
            IndiceQualiteAir.BON, IndiceQualiteAir.TRES_MAUVAIS, LocalDateTime.of(2026, 12, 26, 12, 0));

    @Test
    void publieDansLExchangeCommun() {
        producer.publier(evenement);

        ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(eq("meteosphere.events"), eq("air.quality.changed"), message.capture());
        JsonNode json = jsonMapper.readTree((String) message.getValue());
        assertThat(json.get("zone").asString()).isEqualTo("Tunis");
        assertThat(json.get("ancienNiveau").asString()).isEqualTo("BON");
        assertThat(json.get("nouveauNiveau").asString()).isEqualTo("TRES_MAUVAIS");
    }

    @Test
    void rabbitMQArreteNeBloquePasLaMesure() {
        doThrow(new AmqpConnectException(new RuntimeException("arrêté")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

        assertThatCode(() -> producer.publier(evenement)).doesNotThrowAnyException();
    }
}
