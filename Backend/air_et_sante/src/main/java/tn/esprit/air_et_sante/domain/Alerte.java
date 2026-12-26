package tn.esprit.air_et_sante.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.StatutAlerte;
import tn.esprit.air_et_sante.domain.enums.TypeAlerte;

/** Message créé quand l'air d'une zone devient mauvais pour l'utilisateur, ou redevient correct. */
@Entity
@Table(name = "alertes")
@Getter
@Setter
@NoArgsConstructor
public class Alerte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAlerte;

    private Long userId;
    private String email;
    // Pas de clé étrangère : l'historique reste après la suppression de la zone
    private Long zoneId;
    private String nomZone;

    @Enumerated(EnumType.STRING)
    private TypeAlerte type;

    @Enumerated(EnumType.STRING)
    private IndiceQualiteAir niveau;

    private String polluant;
    private Double concentration;
    private String unite;
    private LocalDateTime dateMesure;
    private String conseil;

    @Enumerated(EnumType.STRING)
    private StatutAlerte statut;

    private int tentatives;
    private String erreur;
    private LocalDateTime dateCreation;
    private LocalDateTime dernierEssai;
    private boolean lue;
}
