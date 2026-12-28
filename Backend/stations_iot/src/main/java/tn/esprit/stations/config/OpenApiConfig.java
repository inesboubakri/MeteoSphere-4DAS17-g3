package tn.esprit.stations.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI stationsOpenAPI() {
        return new OpenAPI()
                .servers(List.of(new Server().url("/api")))
                // bouton « Authorize » de Swagger : coller un token Keycloak
                .components(new Components().addSecuritySchemes("bearer-jwt",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer-jwt"))
                .info(new Info().title("MeteoSphere - API Stations & IoT").version("1.0.0")
                        .description("Stations météo, capteurs, mesures reçues et interventions de maintenance."));
    }

    /** Codes d'erreur de chaque adresse, selon les règles de SecurityConfig. */
    @Bean
    OpenApiCustomizer codesErreur() {
        return api -> api.getPaths().forEach((chemin, adresse) -> adresse.readOperationsMap().forEach((methode, operation) -> {
            boolean lecture = methode == PathItem.HttpMethod.GET;
            boolean publique = lecture && (chemin.equals("/stations") || chemin.equals("/stations/{id}"));
            boolean reserve = !lecture || chemin.startsWith("/maintenance-interventions");
            ApiResponses reponses = operation.getResponses();
            if (operation.getRequestBody() != null) {
                reponses.addApiResponse("400", new ApiResponse().description("Saisie invalide"));
            }
            if (!publique) {
                reponses.addApiResponse("401", new ApiResponse().description("Token absent, invalide ou expiré"));
            }
            if (reserve) {
                reponses.addApiResponse("403", new ApiResponse().description("Droits insuffisants"));
            }
            if (chemin.contains("{")) {
                reponses.addApiResponse("404", new ApiResponse().description("Élément introuvable"));
            }
            if (methode == PathItem.HttpMethod.POST && chemin.equals("/measurements")) {
                reponses.addApiResponse("409", new ApiResponse().description("Capteur en maintenance"));
            }
            if (methode == PathItem.HttpMethod.PUT && chemin.equals("/sensors/{id}")) {
                reponses.addApiResponse("409", new ApiResponse().description("Le type d'un capteur qui a déjà des mesures ne change plus"));
            }
            if (operation.getRequestBody() != null && chemin.startsWith("/stations")) {
                reponses.addApiResponse("503", new ApiResponse().description("Ingestion indisponible : la zone ne peut pas être vérifiée"));
            }
        }));
    }
}
