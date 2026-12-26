package tn.esprit.air_et_sante.config;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.domain.AirZone;

/** Lit l'utilisateur dans le token Keycloak de la requête en cours. */
@Component
public class UtilisateurCourant {

    /** Même règle que SecurityConfig.MON_ID ; vide pour une tâche planifiée ou un test. */
    public Optional<Long> id() {
        return jwt().map(jwt -> jwt.getClaims().getOrDefault("userId", jwt.getClaims().get("compteId")))
                .map(valeur -> Long.valueOf(valeur.toString()));
    }

    public Long idObligatoire() {
        return id().orElseThrow(() -> new IllegalArgumentException("Votre compte n'a pas de numéro d'utilisateur"));
    }

    public Optional<String> email() {
        return jwt().map(jwt -> jwt.getClaimAsString("email")).filter(email -> !email.isBlank());
    }

    /** Une zone personnelle n'est visible que par son propriétaire et l'administrateur. */
    public boolean peutVoir(AirZone zone) {
        if (zone == null || zone.getProprietaireId() == null || jwt().isEmpty()) {
            return true;
        }
        return estAdmin() || id().filter(zone.getProprietaireId()::equals).isPresent();
    }

    private boolean estAdmin() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }

    private Optional<Jwt> jwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof Jwt jwt
                ? Optional.of(jwt) : Optional.empty();
    }
}
