package tn.esprit.air_et_sante.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.prepost.PreAuthorize;

@Configuration
public class OpenApiConfig {

    private static final String TOKEN = "TokenKeycloak";

    @Bean
    public OpenAPI airEtSanteOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Air & Santé API")
                .description("API REST de suivi de la qualité de l'air et des conseils santé")
                .version("1.0.0"))
                // Même adresse que la page ouverte : Gateway (8085) ou accès direct (8086)
                .addServersItem(new Server().url("/api"))
                // Bouton « Authorize » de Swagger : y coller un token de Keycloak
                .components(new Components().addSecuritySchemes(TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(TOKEN));
    }

    /** Codes 401 et 403 : tout demande un token, sauf le lien de désabonnement des emails. */
    @Bean
    OperationCustomizer codesSecurite() {
        return (operation, methode) -> {
            if (!methode.getMethod().getName().equals("desabonnerParJeton")) {
                operation.getResponses().addApiResponse("401", new ApiResponse().description("Token absent, invalide ou expiré"));
            }
            if (methode.hasMethodAnnotation(PreAuthorize.class)) {
                operation.getResponses().addApiResponse("403", new ApiResponse().description("Droits insuffisants"));
            }
            return operation;
        };
    }
}