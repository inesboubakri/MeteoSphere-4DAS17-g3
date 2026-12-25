package tn.esprit.prevision.domain;

import jakarta.persistence.*;
import lombok.*;

/** Écart local d'une ville entre la température mesurée et la température prévue. */
@Entity
@Table(name = "forecast_corrections")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ForecastCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCorrection;

    @Column(nullable = false, unique = true)
    private Long cityId;

    /** À ajouter à la température prévue, en °C (entre -10 et 10). */
    @Column(nullable = false)
    private Double ecartTemperature;
}
