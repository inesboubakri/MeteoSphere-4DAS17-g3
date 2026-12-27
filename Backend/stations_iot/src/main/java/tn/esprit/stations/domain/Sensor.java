package tn.esprit.stations.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Document(collection = "sensors")
public class Sensor {
    @Id private String idSensor;
    @Indexed private String idStation;
    private TypeCapteur type;
    private String unite;
    private StatutStation statut;
    /** Vrai : le simulateur envoie les mesures à la place d'un vrai capteur. */
    private boolean simule;
    /** Pourquoi le capteur est hors ligne ; vide s'il fonctionne. */
    private String panne;
    private Instant derniereMesure;
}
