package tn.esprit.signalements_vigilance.config;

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
import java.util.Set;
import java.util.stream.Stream;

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

    /** Codes d'erreur de chaque adresse, selon les règles de SecurityConfig. */
    @Bean
    OpenApiCustomizer codesErreur() {
        return api -> api.getPaths().forEach((chemin, adresse) -> adresse.readOperationsMap().forEach((methode, operation) -> {
            boolean lecture = methode == PathItem.HttpMethod.GET;
            boolean publique = lecture && Stream.of("/reports", "/vigilance", "/bulletins", "/photos", "/comments").anyMatch(chemin::startsWith);
            boolean creation = methode == PathItem.HttpMethod.POST;
            // ouvert à tout compte connecté : lire, signaler, commenter, voter, s'abonner, marquer ses notifications lues
            boolean ouvert = lecture && !chemin.startsWith("/stats") && !chemin.equals("/subscriptions/{id}")
                    || creation && (chemin.equals("/subscriptions") || chemin.startsWith("/reports") && !chemin.endsWith("/photos"))
                    || chemin.equals("/notifications/lues");
            boolean reserve = !publique && !ouvert;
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
            if (creation && Set.of("/badges", "/vigilance/zones", "/reports/{id}/votes").contains(chemin)
                    || methode == PathItem.HttpMethod.PUT && Set.of("/badges/{id}", "/vigilance/zones/{id}", "/reports/{id}").contains(chemin)) {
                reponses.addApiResponse("409", new ApiResponse().description("Déjà existant, ou le statut ne permet plus cette action"));
            }
            if (chemin.endsWith("/verification")) {
                reponses.addApiResponse("503", new ApiResponse().description("Prévisions indisponible"));
            }
        }));
    }
}
