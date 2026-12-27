package tn.esprit.stations.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Document(collection = "stations")
public class Station {
    @Id private String idStation;
    private String nom;
    private Double latitude;
    private Double longitude;
    /** Code commun aux microservices : « TUN », ou « TUN-01 ». */
    private String zoneId;
    private StatutStation statut;
}
