package tn.esprit.ingestion.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.ingestion.config.RabbitMQConfig;
import tn.esprit.ingestion.service.IngestionService;
import tn.esprit.ingestion.web.dto.CollectionRequestDTO;

import java.time.Duration;

@Component
@RequiredArgsConstructor
@Slf4j
public class CollectionRequestConsumer {

    /** Une collecte plus récente suffit : on ne rappelle pas Open-Meteo pour rien. */
    private static final Duration RECENTE = Duration.ofMinutes(5);

    private final IngestionService ingestionService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = RabbitMQConfig.COLLECTION_REQUESTS_QUEUE)
    public void consume(String message) {
        CollectionRequestDTO request;
        try {
            request = objectMapper.readValue(message, CollectionRequestDTO.class);
        } catch (JsonProcessingException e) {
            log.warn("Demande de collecte ignorée, JSON illisible : {}", e.getOriginalMessage());
            return;
        }
        if (request == null || !"START_COLLECTION".equals(request.getAction())) {
            log.warn("Demande de collecte ignorée, action inconnue : {}", message);
            return;
        }
        log.info("Demande de collecte reçue : {}", message);
        try {
            if (request.getProviderId() == null || request.getProviderId().isBlank()) {
                ingestionService.collectSources(RECENTE); // Prévisions ne connaît pas les sources : toutes les actives
            } else {
                ingestionService.launch(request.getProviderId());
            }
        } catch (RuntimeException e) {
            log.error("Collecte demandée impossible : {}", e.getMessage());
        }
    }
}
