package tn.esprit.prevision.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.prevision.domain.enums.TypePrevision;

import java.time.LocalDateTime;

@Entity
@Table(name = "forecasts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Forecast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idForecast;

    private LocalDateTime dateEmission;
    private LocalDateTime dateCible;

    @Enumerated(EnumType.STRING)
    private TypePrevision typePrevision;

    private Double temperature;
    private Double humidite;
    private Double vitesseVent;
    private Double pression;
    private Double precipitation;
    /** En km ; connue seulement pour les prévisions horaires. */
    private Double visibilite;

    /** Température + écart local de la ville (forecast_corrections) ; calculée à la lecture, jamais stockée. */
    @Transient
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Double temperatureCorrigee;

    @ManyToOne
    @JoinColumn(name = "city_id")
    private City city;

    @ManyToOne
    @JoinColumn(name = "condition_id")
    private WeatherCondition weatherCondition;

    @ManyToOne
    @JoinColumn(name = "model_id")
    private ForecastModel forecastModel;

    /** Ancien nom de dateCible, encore lu par le client Feign d'Air & Santé. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public LocalDateTime getDatePrevision() {
        return dateCible;
    }
}
