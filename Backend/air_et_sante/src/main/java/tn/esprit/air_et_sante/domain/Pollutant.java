package tn.esprit.air_et_sante.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.*;

@Entity
@Table(name = "pollutants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Pollutant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idPollutant;

    private String nom;
    private String symbole;
    private String unite;
    private String effetsSante;
    private Double seuilAlerte;

    // Supprimer un polluant supprime ses relevés et ses conseils santé
    @OneToMany(mappedBy = "pollutant", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<AirReading> airReadings = new ArrayList<>();

    @OneToMany(mappedBy = "pollutant", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<HealthAdvice> healthAdvices = new ArrayList<>();

    @ManyToMany(mappedBy = "pollutants")
    @JsonIgnore
    private List<PollutionSource> pollutionSources = new ArrayList<>();

    @ManyToMany(mappedBy = "pollutants")
    @JsonIgnore
    private List<SensitivityCache> sensitivityCaches = new ArrayList<>();
}
