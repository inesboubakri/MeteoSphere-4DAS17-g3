package tn.esprit.air_et_sante.config;

import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Numéro de l'utilisateur connecté : attribut userId (ahmed, amine), sinon compteId (compte créé par inscription). */
    public static final String MON_ID =
            "(authentication.token.claims['userId'] ?: authentication.token.claims['compteId'])";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Autoriser Swagger et Actuator
                        .requestMatchers("/actuator/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Lien « Ne plus m'alerter » d'un email : le jeton remplace la connexion
                        .requestMatchers(HttpMethod.POST, "/air-alerts/desabonnement").permitAll()
                        // Toutes les autres requêtes nécessitent un token
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
