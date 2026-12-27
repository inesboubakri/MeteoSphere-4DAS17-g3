
package tn.esprit.ingestion.client;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tn.esprit.ingestion.domain.MonitoredZone;
import tn.esprit.ingestion.domain.Provider;

@Component
@RequiredArgsConstructor
public class OpenWeatherClient implements WeatherProviderClient {

    private final RestClient restClient;

    @Value("${openweather.api-key:}")
    private String apiKey;

    @Override
    public String getTypeApi() {
        return "OPEN_WEATHER";
    }

    @Override
    public String collect(Provider provider, MonitoredZone zone) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "La clé API OpenWeather n'est pas configurée."
            );
        }

        String base = provider.getUrlBase().replaceAll("/+$", "");

        String endpoint = base.endsWith("/weather")
                ? base
                : base + "/weather";

        String uri = UriComponentsBuilder.fromUriString(endpoint)
                .queryParam("lat", zone.getLatitude())
                .queryParam("lon", zone.getLongitude())
                .queryParam("appid", apiKey)
                .queryParam("units", "metric")
                .build()
                .encode()
                .toUriString();

        String payload = restClient.get()
                .uri(uri)
                .retrieve()
                .body(String.class);

        if (payload == null || payload.isBlank()) {
            throw new IllegalStateException(
                    "OpenWeather a retourné une réponse vide."
            );
        }

        return payload;
    }
}
