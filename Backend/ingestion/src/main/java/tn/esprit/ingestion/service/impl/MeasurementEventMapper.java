package tn.esprit.ingestion.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.esprit.ingestion.domain.Provider;
import tn.esprit.ingestion.domain.RawObservation;
import tn.esprit.ingestion.web.dto.MeasurementEventDTO;

import java.util.ArrayList;
import java.util.List;

/** Lit les mesures dans la réponse d'Open-Meteo (champ « current ») ou d'OpenWeather (champ « main »). */
@Component
@RequiredArgsConstructor
public class MeasurementEventMapper {

    private final ObjectMapper objectMapper;

    private record Mesure(String type, double value, String unit) {}

    /** Température en °C, ou null si la réponse n'en contient pas. */
    public Double temperature(String payload) {
        return mesures(payload).stream().filter(m -> m.type().equals("temperature")).map(Mesure::value).findFirst().orElse(null);
    }

    /** Messages measurement.received. zoneId est le code commun de la zone (TUN) : les autres microservices le reconnaissent. */
    public List<MeasurementEventDTO> toEvents(RawObservation observation, Provider provider) {
        return mesures(observation.getPayload()).stream().map(m -> MeasurementEventDTO.builder()
                .source(provider.getTypeApi())
                .sourceId(observation.getIdObservation())
                .zoneId(observation.getZoneId())
                .type(m.type()).value(m.value()).unit(m.unit())
                .timestamp(observation.getDateReception().toString())
                .build()).toList();
    }

    private List<Mesure> mesures(String payload) {
        JsonNode root;
        try {
            root = objectMapper.readTree(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Réponse du fournisseur illisible.", e);
        }
        List<Mesure> mesures = new ArrayList<>();
        if (root.has("current")) {
            JsonNode current = root.path("current");
            add(mesures, "temperature", current.path("temperature_2m"), 1, "°C");
            add(mesures, "humidity", current.path("relative_humidity_2m"), 1, "%");
            add(mesures, "wind_speed", current.path("wind_speed_10m"), 1, "km/h");
            add(mesures, "precipitation", current.path("precipitation"), 1, "mm");
        } else {
            add(mesures, "temperature", root.path("main").path("temp"), 1, "°C");
            add(mesures, "humidity", root.path("main").path("humidity"), 1, "%");
            add(mesures, "wind_speed", root.path("wind").path("speed"), 3.6, "km/h"); // OpenWeather répond en m/s
            add(mesures, "precipitation", root.path("rain").path("1h"), 1, "mm");
            add(mesures, "pressure", root.path("main").path("pressure"), 1, "hPa");
        }
        return mesures;
    }

    private static void add(List<Mesure> mesures, String type, JsonNode valeur, double facteur, String unit) {
        if (valeur.isNumber()) {
            mesures.add(new Mesure(type, valeur.asDouble() * facteur, unit));
        }
    }
}
