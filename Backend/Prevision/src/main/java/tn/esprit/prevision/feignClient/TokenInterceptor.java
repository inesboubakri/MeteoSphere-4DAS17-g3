package tn.esprit.prevision.feignClient;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Transmet le token de l'utilisateur au microservice appelé. Ne pas l'utiliser pour une API externe. */
public class TokenInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate requete) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jeton) {
            requete.header("Authorization", "Bearer " + jeton.getToken().getTokenValue());
        }
    }
}
