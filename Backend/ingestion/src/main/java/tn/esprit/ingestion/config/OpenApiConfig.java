package tn.esprit.ingestion.config;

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
    OpenAPI ingestionOpenAPI() {
        return new OpenAPI()
                .servers(List.of(new Server().url("/api")))
                // bouton « Authorize » de Swagger : coller un token Keycloak
                .components(new Components().addSecuritySchemes("bearer-jwt",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer-jwt"))
                .info(new Info()
                        .title("MeteoSphere - API Ingestion")
                        .version("1.0.0")
                        .description("Gestion des fournisseurs, zones surveillées, collectes, observations brutes et erreurs."));
    }

    /** Codes d'erreur de chaque adresse, selon les règles de SecurityConfig. */
    @Bean
    OpenApiCustomizer codesErreur() {
        return api -> api.getPaths().forEach((chemin, adresse) -> adresse.readOperationsMap().forEach((methode, operation) -> {
            boolean lecture = methode == PathItem.HttpMethod.GET;
            boolean reserve = !lecture || !(chemin.startsWith("/monitored-zones") || chemin.startsWith("/airsante")
                    || chemin.equals("/raw-observations/latest") || chemin.startsWith("/raw-observations/zone"));
            ApiResponses reponses = operation.getResponses();
            if (operation.getRequestBody() != null) {
                reponses.addApiResponse("400", new ApiResponse().description("Saisie invalide"));
            }
            // toute l'API demande un compte
            reponses.addApiResponse("401", new ApiResponse().description("Token absent, invalide ou expiré"));
            if (reserve) {
                reponses.addApiResponse("403", new ApiResponse().description("Droits insuffisants"));
            }
            if (chemin.contains("{")) {
                reponses.addApiResponse("404", new ApiResponse().description("Élément introuvable"));
            }
            if (chemin.startsWith("/airsante")) {
                reponses.addApiResponse("503", new ApiResponse().description("Air & Santé indisponible"));
            }
        }));
    }
}
