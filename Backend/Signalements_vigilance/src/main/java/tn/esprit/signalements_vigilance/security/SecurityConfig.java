package tn.esprit.signalements_vigilance.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity // regles @PreAuthorize des controleurs : chacun ne modifie que ses propres lignes
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/actuator/**", "/stats/**").hasRole("admin")
                        // Donnees publiques : lisibles sans token
                        .requestMatchers(HttpMethod.GET, "/reports/**", "/vigilance/**", "/bulletins/**",
                                "/photos/**", "/comments/**").permitAll()
                        // Reserve a l'admin
                        .requestMatchers(HttpMethod.PATCH, "/reports/*/status").hasRole("admin")
                        .requestMatchers("/vigilance/**", "/bulletins/**").hasRole("admin")
                        .requestMatchers(HttpMethod.POST, "/badges/**").hasRole("admin")
                        .requestMatchers(HttpMethod.PUT, "/badges/**").hasRole("admin")
                        .requestMatchers(HttpMethod.DELETE, "/badges/**", "/notifications/**").hasRole("admin")
                        // Tout le reste : utilisateur connecte
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesConverter())));
        return http.build();
    }

    /** Les roles du client sont dans le champ "roles" du token. */
    private JwtAuthenticationConverter rolesConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
