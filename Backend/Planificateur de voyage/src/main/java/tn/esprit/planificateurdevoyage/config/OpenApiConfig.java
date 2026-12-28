package tn.esprit.planificateurdevoyage.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import java.util.Set;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.planificateurdevoyage.web.controller.ActivityController;
import tn.esprit.planificateurdevoyage.web.controller.DestinationClimateController;
import tn.esprit.planificateurdevoyage.web.controller.DestinationController;

@Configuration
public class OpenApiConfig {

    private static final Set<Class<?>> PUBLICS =
            Set.of(DestinationController.class, DestinationClimateController.class, ActivityController.class);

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
                                .description("Jeton JWT émis par le realm Keycloak MeteoSphere (http://localhost:8180/realms/MeteoSphere)")))
                // sans cette ligne, Swagger garde le token sans l'envoyer
                .addSecurityItem(new SecurityRequirement().addList("bearer-jwt"));
    }

    /** Codes 401 et 403 : destinations, climats et activités se lisent sans token. */
    @Bean
    OperationCustomizer codesSecurite() {
        return (operation, methode) -> {
            boolean publique = methode.hasMethodAnnotation(GetMapping.class) && PUBLICS.contains(methode.getBeanType());
            if (!publique) {
                operation.getResponses().addApiResponse("401", new ApiResponse().description("Token absent, invalide ou expiré"));
            }
            if (methode.hasMethodAnnotation(PreAuthorize.class)) {
                operation.getResponses().addApiResponse("403", new ApiResponse().description("Droits insuffisants"));
            }
            return operation;
        };
    }
}
