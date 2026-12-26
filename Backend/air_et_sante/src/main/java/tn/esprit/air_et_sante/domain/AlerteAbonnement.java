package tn.esprit.air_et_sante.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** « M'alerter » : un utilisateur suit une zone. enAlerte évite d'envoyer le même message chaque heure. */
@Entity
@Table(name = "alerte_abonnements", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "zone_id"}))
@Getter
@Setter
@NoArgsConstructor
public class AlerteAbonnement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAbonnement;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    // Copie de l'adresse du compte Keycloak
    @Column(nullable = false)
    private String email;

    // Supprimer une zone supprime ses abonnements
    @ManyToOne(optional = false)
    @JoinColumn(name = "zone_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AirZone zone;

    private boolean enAlerte;

    // Permet de se désabonner depuis l'email, sans se connecter
    @Column(nullable = false, unique = true)
    private String jeton;
}
