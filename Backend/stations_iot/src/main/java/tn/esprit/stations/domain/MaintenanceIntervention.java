package tn.esprit.stations.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
@Document(collection = "maintenance_logs")
public class MaintenanceIntervention {
    @Id private String idIntervention;
    @Indexed private String idStation;
    private TypeIntervention type;
    private LocalDate dateIntervention;
    private String description;
    private String technicien;
}
