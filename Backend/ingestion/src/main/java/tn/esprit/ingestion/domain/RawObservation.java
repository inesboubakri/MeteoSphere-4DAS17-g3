package tn.esprit.ingestion.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Document(collection = "raw_observations")
public class RawObservation {
    @Id private String idObservation;
    private String idJob;
    private String zoneId;
    /** JSON brut retourné par le fournisseur : conservé sans transformation métier. */
    private String payload;
    private Instant dateReception;
}
