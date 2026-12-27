package tn.esprit.stations.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Document(collection = "measurements")
@CompoundIndex(def = "{'idSensor': 1, 'timestamp': -1}")
@CompoundIndex(def = "{'idStation': 1, 'timestamp': -1}")
public class Measurement {
    @Id private String idMeasurement;
    private String idSensor;
    private String idStation;
    private Double valeur;
    private String unite;
    /** Une mesure est supprimée après 7 jours, sinon la base grossirait sans fin. */
    @Indexed(expireAfter = "7d")
    private Instant timestamp;
}
