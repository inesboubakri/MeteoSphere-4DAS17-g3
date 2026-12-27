package tn.esprit.ingestion.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Document(collection = "monitored_zones")
public class MonitoredZone {
    /** Code commun à tous les microservices : TUN, SFX... */
    @Id private String idZone;
    private String nom;
    private Double latitude;
    private Double longitude;
    private boolean actif;
}
