
package tn.esprit.ingestion.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tn.esprit.ingestion.web.dto.airsante.PollutantDTO;

import java.util.List;

@Component
public class AirSanteClient {

    @Value("${airsante.service.url:http://localhost:8086}")
    private String airSanteUrl;

    public List<PollutantDTO> getPollutants() {
        return RestClient.builder()
                .baseUrl(airSanteUrl)
                .build()
                .get()
                .uri("/pollutants")
                .retrieve()
                .body(new ParameterizedTypeReference<List<PollutantDTO>>() {});
    }
}
