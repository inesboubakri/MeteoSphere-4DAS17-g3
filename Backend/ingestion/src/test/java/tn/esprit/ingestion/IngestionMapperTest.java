package tn.esprit.ingestion;

import org.junit.jupiter.api.Test;
import tn.esprit.ingestion.web.dto.ProviderRequestDTO;
import tn.esprit.ingestion.web.mapper.IngestionMapper;
import static org.assertj.core.api.Assertions.assertThat;

class IngestionMapperTest {
    private final IngestionMapper mapper = new IngestionMapper();

    @Test
    void mapsProviderRequest() {
        var provider = mapper.toProvider(new ProviderRequestDTO(
                "Open-Meteo", "https://api.open-meteo.com", "OPEN_METEO", 1800, true));
        assertThat(provider.getNom()).isEqualTo("Open-Meteo");
        assertThat(provider.getFrequenceSecondes()).isEqualTo(1800);
        assertThat(provider.isActif()).isTrue();
    }
}
