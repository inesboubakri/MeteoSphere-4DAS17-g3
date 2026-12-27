package tn.esprit.signalements_vigilance.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI signalementsOpenApi() {
        return new OpenAPI()
                .servers(List.of(new Server().url("/api")))
                // bouton « Authorize » de Swagger : coller un token Keycloak
                .components(new Components().addSecuritySchemes("bearer-jwt",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer-jwt"))
                .info(new Info()
                .title("MeteoSphere - Signalements & Vigilance")
                .version("0.0.1")
                .description("Signalements citoyens (photos, commentaires, votes, badges), vigilance par zone, "
                        + "bulletins officiels et abonnements aux notifications. Base MySQL, enregistre dans Eureka."));
    }
}
