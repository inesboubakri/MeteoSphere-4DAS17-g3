package tn.esprit.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Sécurité de l'API Gateway unique (realm Keycloak partagé MeteoSphere, port 8180).
 * Les données publiques (destinations, climats, activités) restent lisibles sans token.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        // Actuator, Eureka, documentation Swagger/OpenAPI
                        .pathMatchers(
                                "/actuator/**",
                                "/eureka/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/webjars/**",
                                "/v3/api-docs/**",
                                "/api/v3/api-docs/**"
                        ).permitAll()
                        // Données publiques de Voyages lisibles sans token (GET uniquement)
                        .pathMatchers(HttpMethod.GET,
                                "/api/destinations/**",
                                "/api/destination-climates/**",
                                "/api/activities/**"
                        ).permitAll()
                        // Toutes les autres requêtes nécessitent un JWT valide du realm MeteoSphere
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }
}
