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
import tn.esprit.planificateurdevoyage.domain.enums.PackingCategory;

@Node("PackingItem")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PackingItem {

    @Id
    @GeneratedValue(UUIDStringGenerator.class)
    private String id;

    private String objet;
    private PackingCategory categorie;
    private String raisonMeteo;
    private Boolean coche;

    @Relationship(type = "PACKED_FOR_TRIP", direction = Relationship.Direction.OUTGOING)
    private Trip trip;
}
