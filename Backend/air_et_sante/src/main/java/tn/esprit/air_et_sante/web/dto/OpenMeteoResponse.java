package tn.esprit.air_et_sante.web.dto;

import java.time.LocalDateTime;

// Copie du JSON renvoyé par l'API externe Open-Meteo : les noms sont exactement les clés du JSON
public record OpenMeteoResponse(Current current) {

    public record Current(LocalDateTime time, Double pm10, Double pm2_5, Double carbon_monoxide,
                          Double nitrogen_dioxide, Double sulphur_dioxide, Double ozone) {
    }
}
