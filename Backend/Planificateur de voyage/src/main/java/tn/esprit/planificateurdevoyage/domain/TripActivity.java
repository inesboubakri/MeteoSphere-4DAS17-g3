package tn.esprit.planificateurdevoyage.domain;

import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.support.UUIDStringGenerator;
import tn.esprit.planificateurdevoyage.domain.enums.TripActivityStatus;

@Node("TripActivity")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripActivity {

    @Id
    @GeneratedValue(UUIDStringGenerator.class)
    private String id;

    private LocalDate jour;
    private LocalTime heure;
    private TripActivityStatus statut;

    @Relationship(type = "FOR_STOP", direction = Relationship.Direction.OUTGOING)
    private TripStop stop;

    @Relationship(type = "USES_ACTIVITY", direction = Relationship.Direction.OUTGOING)
    private Activity activity;

    @Relationship(type = "RAIN_ALTERNATIVE", direction = Relationship.Direction.OUTGOING)
    private Activity alternativePluie;
}
