package tn.esprit.air_et_sante.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;
import java.time.LocalDateTime;

@Entity
@Table(name = "air_readings", indexes = @Index(name = "idx_reading_zone_polluant_date",
        columnList = "air_zone_id_zone, pollutant_id_pollutant, date_mesure"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AirReading {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idReading;

    private Double concentration;
    private LocalDateTime dateMesure;

    @Enumerated(EnumType.STRING)
    private SourceReleve source;

    @Enumerated(EnumType.STRING)
    private IndiceQualiteAir indice;

    @ManyToOne
    @JoinColumn(name = "air_zone_id_zone")
    private AirZone airZone;

    @ManyToOne
    @JoinColumn(name = "pollutant_id_pollutant")
    private Pollutant pollutant;
}
