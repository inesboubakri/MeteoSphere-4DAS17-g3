package tn.esprit.planificateurdevoyage.domain;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.support.UUIDStringGenerator;
import tn.esprit.planificateurdevoyage.domain.enums.TripStatus;

@Node("Trip")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Trip {

    @Id
    @GeneratedValue(UUIDStringGenerator.class)
    private String id;

    private String userId;
    private String titre;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private TripStatus statut;
    private Integer nbVoyageurs;
    private Double scoreMeteo;
}
