package tn.esprit.air_et_sante.domain;

import tn.esprit.air_et_sante.domain.enums.SituationSante;
import java.util.HashSet;
import java.util.Set;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "sensitivity_cache")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SensitivityCache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCache;

    // Identifiant de l'utilisateur (Keycloak) : pas de clé étrangère, il vit dans un autre service
    private Long userId;

    @Enumerated(EnumType.STRING)
    private ProfilSante profil;

    // Vide seulement pour les profils créés avant l'ajout de l'âge
    private Integer age;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "sensitivity_cache_situations", joinColumns = @JoinColumn(name = "id_cache"))
    @Column(name = "situation")
    @Enumerated(EnumType.STRING)
    private Set<SituationSante> situations = new HashSet<>();

    private LocalDateTime dateMiseAJour;

    @ManyToMany
    @JoinTable(
            name = "sensitivity_cache_pollutants",
            joinColumns = @JoinColumn(name = "sensitivity_caches_id_cache"),
            inverseJoinColumns = @JoinColumn(name = "pollutants_id_pollutant")
    )
    private List<Pollutant> pollutants = new ArrayList<>();

    /** Une personne âgée, un jeune enfant, une grossesse ou un cœur malade : seuils plus bas, comme pour un profil sensible. */
    public ProfilSante profilDeCalcul() {
        boolean fragile = age != null && (age <= 6 || age >= 65)
                || situations.contains(SituationSante.FEMME_ENCEINTE)
                || situations.contains(SituationSante.MALADIE_CARDIAQUE);
        return fragile && profil != ProfilSante.ASTHMATIQUE ? ProfilSante.PERSONNE_AGEE : profil;
    }
}
