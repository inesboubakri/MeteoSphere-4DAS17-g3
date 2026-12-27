package tn.esprit.configserver;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.config.environment.PropertySource;
import org.springframework.cloud.config.server.environment.EnvironmentRepository;

/** Lit les vrais fichiers de Backend/config-repo. */
@SpringBootTest
class ConfigServerApplicationTests {

    @Autowired private EnvironmentRepository repository;

    private List<PropertySource> sources(String service) {
        return repository.findOne(service, "default", null).getPropertySources();
    }

    @Test
    void chaqueServiceRecoitSonFichierEtLaConfigurationCommune() {
        for (var service : Map.of("gateway", 8085, "prevision", 8083, "air-et-sante", 8086, "refuges", 8081,
                "signalements-vigilance", 8084, "ingestion", 8082, "stations-iot", 8088).entrySet()) {
            List<PropertySource> sources = sources(service.getKey());
            assertEquals(2, sources.size(), service.getKey());
            assertEquals(String.valueOf(service.getValue()), sources.getFirst().getSource().get("server.port").toString());
            assertTrue(sources.getLast().getSource().containsKey("eureka.client.service-url.defaultZone"));
        }
        assertEquals(2, sources("planificateur-voyages").size());
    }

    @Test
    void aucunSecretDansConfigRepo() {
        for (String service : List.of("gateway", "prevision", "air-et-sante", "planificateur-voyages", "refuges",
                "signalements-vigilance", "ingestion", "stations-iot")) {
            sources(service).forEach(s -> s.getSource().forEach((cle, valeur) -> {
                if (cle.toString().matches(".*(password|api[.-]key|secret).*")) {
                    assertTrue(valeur.toString().isEmpty() || valeur.toString().startsWith("${"), cle + " doit rester hors de Git");
                }
            }));
        }
    }
}
