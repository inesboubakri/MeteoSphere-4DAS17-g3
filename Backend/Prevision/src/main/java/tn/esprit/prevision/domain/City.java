package tn.esprit.prevision.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Entity
@Table(name = "cities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class City {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCity;

    private String nom;
    private String pays;
    private Double latitude;
    private Double longitude;

    /** Zone partagée avec les autres microservices (mesures, vigilance...). */
    private String zoneId;

    @OneToMany(mappedBy = "city")
    @JsonIgnore
    private List<Forecast> forecasts;

    /** « TUN-01 » (un capteur, un quartier) fait partie de la zone « TUN ». */
    public boolean couvre(String zone) {
        return zoneId != null && zone != null && (zone.equals(zoneId) || zone.startsWith(zoneId + "-"));
    }
}
