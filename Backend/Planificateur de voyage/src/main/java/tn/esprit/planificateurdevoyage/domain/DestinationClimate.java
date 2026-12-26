package tn.esprit.planificateurdevoyage.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.support.UUIDStringGenerator;

@Node("DestinationClimate")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DestinationClimate {

    @Id
    @GeneratedValue(UUIDStringGenerator.class)
    private String id;

    private Integer mois;
    private Double temperatureMoyenne;
    private Double pluieMoyenne;
    private Double ensoleillement;
    private Double scoreSaison;

    @Relationship(type = "CLIMATE_FOR", direction = Relationship.Direction.OUTGOING)
    private Destination destination;
}
