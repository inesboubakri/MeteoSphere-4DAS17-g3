package tn.esprit.air_et_sante.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.customizers.ServerBaseUrlCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.util.ForwardedHeaderUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI airEtSanteOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Air & Santé API")
                .description("API REST de surveillance de la qualité de l'air et de conseils santé")
                .version("1.0.0"));
    }

    /**
     * Appelé via la Gateway (/air-et-sante/** avec StripPrefix=1), le service reçoit les en-têtes
     * X-Forwarded-Host/Port/Proto (adresse de la Gateway) et X-Forwarded-Prefix=/air-et-sante.
     * On en déduit l'URL du serveur affichée par Swagger, pour que "Try it out" envoie ses requêtes
     * à la Gateway et non directement à l'instance. Appelé en direct (sans ces en-têtes), rien ne change.
     */
    @Bean
    public ServerBaseUrlCustomizer gatewayServerUrlCustomizer() {
        return (serverBaseUrl, request) -> {
            HttpHeaders headers = request.getHeaders();
            if (headers.getFirst("X-Forwarded-Host") == null && headers.getFirst("X-Forwarded-Prefix") == null) {
                return serverBaseUrl;
            }
            UriComponentsBuilder url = ForwardedHeaderUtils.adaptFromForwardedHeaders(URI.create(serverBaseUrl), headers);
            String prefix = headers.getFirst("X-Forwarded-Prefix");
            if (prefix != null && !prefix.isBlank()) {
                String path = url.build().getPath();
                url.replacePath(prefix + (path == null ? "" : path));
            }
            return url.toUriString();
        };
    }
}
