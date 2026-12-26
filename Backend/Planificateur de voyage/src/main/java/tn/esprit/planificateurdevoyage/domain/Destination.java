package tn.esprit.planificateurdevoyage.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.support.UUIDStringGenerator;
import tn.esprit.planificateurdevoyage.domain.enums.DestinationType;

@Node("Destination")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Destination {

    @Id
    @GeneratedValue(UUIDStringGenerator.class)
    private String id;

    private String nom;
    private String pays;
    private Double latitude;
    private Double longitude;
    private DestinationType type;
    private String description;
}
