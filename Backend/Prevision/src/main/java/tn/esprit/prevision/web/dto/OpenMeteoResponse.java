package tn.esprit.prevision.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** JSON d'Open-Meteo : une liste par grandeur, alignée sur la liste « time ». */
public record OpenMeteoResponse(Hourly hourly, Daily daily) {

    public record Hourly(List<LocalDateTime> time,
                         @JsonProperty("temperature_2m") List<Double> temperature,
                         @JsonProperty("relative_humidity_2m") List<Double> humidite,
                         @JsonProperty("wind_speed_10m") List<Double> vent,
                         @JsonProperty("pressure_msl") List<Double> pression,
                         List<Double> precipitation,
                         @JsonProperty("weather_code") List<Integer> code,
                         List<Double> visibility) {
    }

    public record Daily(List<LocalDate> time,
                        @JsonProperty("temperature_2m_max") List<Double> temperature,
                        @JsonProperty("relative_humidity_2m_mean") List<Double> humidite,
                        @JsonProperty("wind_speed_10m_max") List<Double> vent,
                        @JsonProperty("pressure_msl_mean") List<Double> pression,
                        @JsonProperty("precipitation_sum") List<Double> precipitation,
                        @JsonProperty("weather_code") List<Integer> code) {
    }
}
