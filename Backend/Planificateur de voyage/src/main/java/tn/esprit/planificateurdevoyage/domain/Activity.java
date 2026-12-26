package tn.esprit.planificateurdevoyage.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.support.UUIDStringGenerator;
import tn.esprit.planificateurdevoyage.domain.enums.ActivityType;

@Node("Activity")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Activity {

    @Id
    @GeneratedValue(UUIDStringGenerator.class)
    private String id;

    private String nom;
    private ActivityType type;
    private Double temperatureMinIdeale;
    private Double temperatureMaxIdeale;
    private Double ventMax;
    private Double pluieMax;
    private String description;
}
