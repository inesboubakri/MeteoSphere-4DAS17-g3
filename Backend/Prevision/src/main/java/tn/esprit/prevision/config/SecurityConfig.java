package tn.esprit.prevision.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** Prévisions est un « resource server » : il vérifie le token Keycloak puis le rôle (atelier sécurité). */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // pas de cookie de session : le token est envoyé à chaque requête
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Swagger et Actuator
                        .requestMatchers("/actuator/**", "/swagger-ui.html", "/swagger-ui/**", "/api-docs/**").permitAll()
                        // Données publiques : visiteurs et autres microservices
                        .requestMatchers(HttpMethod.GET, "/cities/**", "/weather-conditions/**", "/forecasts/**").permitAll()
                        // Assistant météo : tout utilisateur connecté
                        .requestMatchers(HttpMethod.POST, "/weather-assistant").authenticated()
                        // Tout le reste est réservé à l'administrateur
                        .anyRequest().hasRole("admin"))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
