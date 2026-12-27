
package tn.esprit.ingestion.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.esprit.ingestion.domain.Provider;
import tn.esprit.ingestion.domain.RawObservation;
import tn.esprit.ingestion.domain.MonitoredZone;
import tn.esprit.ingestion.web.dto.MeasurementEventDTO;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class MeasurementEventMapper {

    private final ObjectMapper objectMapper;

    public List<MeasurementEventDTO> toEvents(
            RawObservation observation,
            Provider provider,
            MonitoredZone zone) {

        List<MeasurementEventDTO> events = new ArrayList<>();

        try {
            JsonNode root = objectMapper.readTree(observation.getPayload());

            String source = provider.getTypeApi()
                    .trim().toUpperCase();

            String timestamp = observation.getDateReception() != null
                    ? observation.getDateReception().toString()
                    : Instant.now().toString();

            if (source.contains("OPEN_METEO")) {

                JsonNode current = root.path("current");

                add(events, source, observation, zone,
                        "temperature", current.path("temperature_2m"), "°C", timestamp);

                add(events, source, observation, zone,
                        "humidity", current.path("relative_humidity_2m"), "%", timestamp);

                add(events, source, observation, zone,
                        "wind_speed", current.path("wind_speed_10m"), "km/h", timestamp);

                add(events, source, observation, zone,
                        "precipitation", current.path("precipitation"), "mm", timestamp);

            } else if (source.contains("OPEN_WEATHER")) {

                JsonNode main = root.path("main");
                JsonNode wind = root.path("wind");
                JsonNode weather = root.path("weather");

                add(events, source, observation, zone,
                        "temperature", main.path("temp"), "°C", timestamp);

                add(events, source, observation, zone,
                        "humidity", main.path("humidity"), "%", timestamp);

                if (wind.has("speed") && wind.get("speed").isNumber()) {
                    double windKmh = wind.get("speed").asDouble() * 3.6;
                    addValue(events, source, observation, zone,
                            "wind_speed", windKmh, "km/h", timestamp);
                }

                add(events, source, observation, zone,
                        "pressure", main.path("pressure"), "hPa", timestamp);

            }

        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Impossible de convertir l'observation en événements.", e);
        }

        return events;
    }

    private void add(
            List<MeasurementEventDTO> events,
            String source,
            RawObservation observation,
            MonitoredZone zone,
            String type,
            JsonNode node,
            String unit,
            String timestamp) {

        if (node != null && node.isNumber()) {
            addValue(events, source, observation, zone,
                    type, node.asDouble(), unit, timestamp);
        }
    }

    private void addValue(
            List<MeasurementEventDTO> events,
            String source,
            RawObservation observation,
            MonitoredZone zone,
            String type,
            Double value,
            String unit,
            String timestamp) {

        events.add(MeasurementEventDTO.builder()
                .source(source)
                .sourceId(observation.getIdObservation())
                .zoneId(zone.getIdZone())
                .type(type)
                .value(value)
                .unit(unit)
                .timestamp(timestamp)
                .build());
    }
}

