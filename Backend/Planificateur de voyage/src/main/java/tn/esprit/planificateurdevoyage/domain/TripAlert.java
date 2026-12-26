package tn.esprit.planificateurdevoyage.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.support.UUIDStringGenerator;

/** Alerte trip.weather.alert gardée pour la cloche de notifications du site. */
@Node("TripAlert")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripAlert {

    @Id
    @GeneratedValue(UUIDStringGenerator.class)
    private String id;
    private String tripId;
    private String userId;
    private String titreVoyage;
    private String destination;
    private String typeAlerte;
    private String severite;
    private String message;
    private LocalDateTime date;
    private boolean lue;
}
