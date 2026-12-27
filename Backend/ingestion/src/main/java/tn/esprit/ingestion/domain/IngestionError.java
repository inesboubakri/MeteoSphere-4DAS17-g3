package tn.esprit.ingestion.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Document(collection = "ingestion_errors")
public class IngestionError {
    @Id private String idError;
    private String idJob;
    private String message;
    private Integer codeHttp;
    @Indexed(expireAfter = "7d")
    private Instant dateErreur;
    private boolean traite;
}
