package tn.esprit.air_et_sante.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;
import java.util.*;

@Entity
@Table(name = "pollution_sources")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PollutionSource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idSource;

    private String nom;

    @Enumerated(EnumType.STRING)
    private TypeSourcePollution type;

    private Double latitude;
    private Double longitude;
    private String typeEmission;

    @ManyToOne
    @JoinColumn(name = "air_zone_id_zone")
    private AirZone airZone;

    @ManyToMany
    @JoinTable(
            name = "pollution_sources_pollutants",
            joinColumns = @JoinColumn(name = "pollution_sources_id_source"),
            inverseJoinColumns = @JoinColumn(name = "pollutants_id_pollutant")
    )
    private List<Pollutant> pollutants = new ArrayList<>();
}
