package tn.esprit.ingestion.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI ingestionOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("MeteoSphere - API Ingestion")
                .version("1.0.0")
                .description("Gestion des fournisseurs, zones surveillées, collectes, observations brutes et erreurs."));
    }
}
