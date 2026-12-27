package tn.esprit.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/** La Gateway vérifie le token Keycloak ; chaque microservice vérifie ensuite le rôle. */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity serverHttpSecurity) {
        return serverHttpSecurity.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**", "/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**",
                                "/api/api-docs/**", "/api/v3/api-docs/**", "/api/voyages-docs", "/api/refuges-docs", "/api/signalements-docs", "/api/ingestion-docs", "/api/stations-docs").permitAll()
                        // Lien « Ne plus m'alerter » d'un email : le jeton remplace la connexion
                        .pathMatchers(HttpMethod.POST, "/api/air-alerts/desabonnement").permitAll()
                        // Données publiques, lisibles sans compte
                        .pathMatchers(HttpMethod.GET, "/api/cities/**", "/api/weather-conditions/**", "/api/forecasts/**",
                                "/api/destinations/**", "/api/destination-climates/**", "/api/activities/**",
                                "/api/shelters/**", "/api/supplies/**",
                                "/api/reports/**", "/api/vigilance/**", "/api/bulletins/**",
                                "/api/stations", "/api/stations/*").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}
