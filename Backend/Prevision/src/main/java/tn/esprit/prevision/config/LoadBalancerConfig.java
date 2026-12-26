package tn.esprit.prevision.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * C. Partie 3 — Configuration Dynamique avec Eureka Server
 * Méthode 2 : via application.properties
 *
 * <p>Cette classe crée un {@link RestClient} décoré avec {@code @LoadBalanced}.
 * Spring Cloud LoadBalancer intercepte chaque appel dont le host correspond
 * au nom logique d'un service enregistré dans Eureka (ex. "gateway")
 * et applique la stratégie Round-Robin par défaut pour choisir l'instance cible.
 *
 * <p>La stratégie (Round-Robin) et le cache (TTL 30 s) sont entièrement configurés
 * dans {@code application.properties} — aucun code Java supplémentaire n'est requis
 * pour changer de stratégie.
 */
@Configuration
public class LoadBalancerConfig {

    /**
     * RestClient load-balancé.
     *
     * <p>Utilisation dans un service :
     * <pre>{@code
     *   @Autowired RestClient.Builder restClientBuilder;
     *
     *   String response = restClientBuilder.build()
     *       .get()
     *       .uri("http://gateway/api/some-resource")
     *       .retrieve()
     *       .body(String.class);
     * }</pre>
     *
     * <p>L'URL {@code http://gateway/...} est résolue dynamiquement via Eureka :
     * le nom logique {@code gateway} est remplacé par l'adresse IP/port réelle
     * d'une instance saine, choisie en Round-Robin.
     */
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}
