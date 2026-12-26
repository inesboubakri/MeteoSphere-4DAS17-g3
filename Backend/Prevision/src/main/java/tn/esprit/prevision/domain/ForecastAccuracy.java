package tn.esprit.prevision.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "forecast_accuracy")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ForecastAccuracy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAccuracy;

    private LocalDate dateEvaluation;
    private Long cityId;
    /** Écart absolu moyen entre prévu et mesuré, en °C. */
    private Double erreurMoyenne;
    /** Part des prévisions proches de la mesure, en %. */
    private Double tauxPrecision;

    @ManyToOne
    @JoinColumn(name = "model_id")
    private ForecastModel forecastModel;
}
