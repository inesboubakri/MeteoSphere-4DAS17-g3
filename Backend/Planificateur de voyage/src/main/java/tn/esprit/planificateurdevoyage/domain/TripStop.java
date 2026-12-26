package tn.esprit.planificateurdevoyage.domain;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.support.UUIDStringGenerator;

@Node("TripStop")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripStop {

    @Id
    @GeneratedValue(UUIDStringGenerator.class)
    private String id;

    private LocalDate arrivee;
    private LocalDate depart;
    private Integer ordre;

    @Relationship(type = "BELONGS_TO_TRIP", direction = Relationship.Direction.OUTGOING)
    private Trip trip;

    @Relationship(type = "AT_DESTINATION", direction = Relationship.Direction.OUTGOING)
    private Destination destination;
}
