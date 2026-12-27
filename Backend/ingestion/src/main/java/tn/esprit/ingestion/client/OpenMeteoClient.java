
package tn.esprit.ingestion.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tn.esprit.ingestion.domain.MonitoredZone;
import tn.esprit.ingestion.domain.Provider;

@Component
@RequiredArgsConstructor
public class OpenMeteoClient implements WeatherProviderClient {

    private final RestClient restClient;

    @Override
    public String getTypeApi() {
        return "OPEN_METEO";
    }

    @Override
    public String collect(Provider provider, MonitoredZone zone) {

        String base = provider.getUrlBase().replaceAll("/+$", "");

        String endpoint = base.endsWith("/v1/forecast")
                ? base
                : base + "/v1/forecast";

        String uri = UriComponentsBuilder.fromUriString(endpoint)
                .queryParam("latitude", zone.getLatitude())
                .queryParam("longitude", zone.getLongitude())
                .queryParam("current",
                        "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,wind_speed_10m,wind_direction_10m,weather_code,pressure_msl,visibility")
                .queryParam("timezone", "auto")
                .build()
                .encode()
                .toUriString();

        String payload = restClient.get()
                .uri(uri)
                .retrieve()
                .body(String.class);

        if (payload == null || payload.isBlank()) {
            throw new IllegalStateException(
                    "Open-Meteo a retourné une réponse vide."
            );
        }

        return payload;
    }
}
