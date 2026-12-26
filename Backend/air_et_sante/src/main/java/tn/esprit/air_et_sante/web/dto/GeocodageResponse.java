package tn.esprit.air_et_sante.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Copie du JSON d'Open-Meteo Geocoding : results est absent si aucun lieu ne porte ce nom. */
public record GeocodageResponse(List<Lieu> results) {
    public record Lieu(String name, double latitude, double longitude, String country, String admin1,
                       @JsonProperty("country_code") String countryCode) {
    }
}
