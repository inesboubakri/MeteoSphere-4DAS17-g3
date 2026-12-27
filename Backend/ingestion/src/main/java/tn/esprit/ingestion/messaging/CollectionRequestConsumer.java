package tn.esprit.ingestion.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.ingestion.service.IngestionService;
import tn.esprit.ingestion.web.dto.CollectionRequestDTO;

@Component
@RequiredArgsConstructor
@Slf4j
public class CollectionRequestConsumer {

    private final IngestionService ingestionService;
    private final ObjectMapper objectMapper;

    @RabbitListener(
            queues = "ingestion.collection.requests"
    )
    public void consume(String message) {

        try {
            CollectionRequestDTO request =
                    objectMapper.readValue(
                            message,
                            CollectionRequestDTO.class
                    );

            if (!"START_COLLECTION".equals(request.getAction())) {
                log.warn("Action inconnue : {}", request.getAction());
                return;
            }

            if (request.getProviderId() == null ||
                    request.getProviderId().isBlank()) {
                log.warn("ProviderId manquant dans la demande.");
                return;
            }

            log.info("Demande de collecte reçue pour provider={}",
                    request.getProviderId());

            ingestionService.launch(request.getProviderId());

            log.info("Collecte terminée pour provider={}",
                    request.getProviderId());

        } catch (Exception e) {
            log.error("Erreur lors du traitement de la demande : {}",
                    e.getMessage(), e);
        }
    }
}