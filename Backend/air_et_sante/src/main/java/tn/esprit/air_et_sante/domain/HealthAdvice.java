package tn.esprit.air_et_sante.domain;

import tn.esprit.air_et_sante.domain.enums.SituationSante;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;

@Entity
@Table(name = "health_advice")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HealthAdvice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAdvice;

    @Enumerated(EnumType.STRING)
    private IndiceQualiteAir niveau;

    @Enumerated(EnumType.STRING)
    private ProfilSante profil;

    // Critères facultatifs : aucun critère = conseil général, pour tout le monde
    @Enumerated(EnumType.STRING)
    private SituationSante situation;

    private Integer ageMin;
    private Integer ageMax;

    private String message;

    // Organisme dont le conseil s'inspire
    private String source;

    // Vide : valable quel que soit le polluant
    @ManyToOne
    @JoinColumn(name = "pollutant_id_pollutant")
    private Pollutant pollutant;
}
