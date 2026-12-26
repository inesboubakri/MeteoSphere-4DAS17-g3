package tn.esprit.planificateurdevoyage.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Configuration dynamique du load balancing avec Eureka Server.
 * Spring Cloud LoadBalancer intercepte les appels vers des noms logiques
 * enregistrés dans Eureka (ex. "prevision", "refuges") et applique
 * la stratégie Round-Robin par défaut.
 */
@Configuration
public class LoadBalancerConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}
