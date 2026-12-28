package tn.esprit.prevision.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI previsionOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Prévisions Météo API")
                        .description("API REST de gestion des prévisions météorologiques (MS3)")
                        .version("1.0.0"))
                .servers(List.of(new Server().url("/api")))
                // bouton « Authorize » : coller le token Keycloak
                .components(new Components().addSecuritySchemes("keycloak", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("keycloak"));
    }

    /** Codes 401 et 403 de chaque adresse, selon les règles de SecurityConfig. */
    @Bean
    OpenApiCustomizer codesSecurite() {
        return api -> api.getPaths().forEach((chemin, adresse) -> adresse.readOperationsMap().forEach((methode, operation) -> {
            boolean publique = methode == PathItem.HttpMethod.GET
                    && Stream.of("/cities", "/weather-conditions", "/forecasts").anyMatch(chemin::startsWith);
            if (!publique) {
                operation.getResponses().addApiResponse("401", new ApiResponse().description("Token absent, invalide ou expiré"));
            }
            if (!publique && !chemin.equals("/weather-assistant")) {
                operation.getResponses().addApiResponse("403", new ApiResponse().description("Réservé à l'administrateur"));
            }
        }));
    }
}
