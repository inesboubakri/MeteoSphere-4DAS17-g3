package tn.esprit.stations.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/actuator/health/**", "/actuator/info", "/swagger-ui.html", "/swagger-ui/**",
                                "/webjars/**", "/v3/api-docs/**").permitAll()
                        // Carte des stations : visible sans compte
                        .pathMatchers(HttpMethod.GET, "/stations", "/stations/*").permitAll()
                        .pathMatchers(HttpMethod.GET, "/stations/*/stats", "/sensors/**", "/measurements/**").authenticated()
                        // Les capteurs envoient leurs mesures ; l'admin aussi, pour la démonstration
                        .pathMatchers(HttpMethod.POST, "/measurements").hasAnyRole("capteur", "admin")
                        .anyExchange().hasRole("admin"))
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}
