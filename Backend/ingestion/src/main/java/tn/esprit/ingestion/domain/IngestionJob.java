package tn.esprit.ingestion.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Document(collection = "ingestion_jobs")
public class IngestionJob {
    @Id private String idJob;
    private String idProvider;
    @Indexed(expireAfter = "7d")
    private Instant dateDebut;
    private Instant dateFin;
    private StatutJob statut;
    private int nbObservations;
}
