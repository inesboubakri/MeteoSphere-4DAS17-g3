package tn.esprit.planificateurdevoyage.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI planificateurOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Planificateur de Voyages API")
                        .description("API REST de gestion des destinations, voyages, étapes, activités et valises avec Neo4j (MS7)")
                        .version("1.0.0"))
                .servers(List.of(new Server().url("/api")))
                .components(new Components().addSecuritySchemes("bearer-jwt",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Jeton JWT émis par le realm Keycloak MeteoSphere (http://localhost:8180/realms/MeteoSphere)")));
    }
}
