package tn.esprit.air_et_sante.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.OrigineZone;
import tn.esprit.air_et_sante.domain.enums.TypeZone;
import java.util.*;

@Entity
@Table(name = "air_zones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AirZone {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idZone;

    private String nom;
    private Double latitude;
    private Double longitude;

    @Enumerated(EnumType.STRING)
    private TypeZone type;

    @Enumerated(EnumType.STRING)
    private OrigineZone origine;

    // Rempli seulement pour une zone personnelle : numéro de l'utilisateur (Keycloak)
    private Long proprietaireId;

    // Supprimer une zone supprime ses sources de pollution et ses relevés
    @OneToMany(mappedBy = "airZone", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<PollutionSource> pollutionSources = new ArrayList<>();

    @OneToMany(mappedBy = "airZone", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<AirReading> airReadings = new ArrayList<>();
}
