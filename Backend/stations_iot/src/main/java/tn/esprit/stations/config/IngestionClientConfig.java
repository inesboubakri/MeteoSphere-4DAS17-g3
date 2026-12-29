package tn.esprit.stations.config;

import io.micrometer.observation.ObservationRegistry;
import io.netty.channel.ChannelOption;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.oauth2.client.AuthorizedClientServiceReactiveOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.ReactiveOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.reactive.function.client.ServerOAuth2AuthorizedClientExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import reactor.netty.http.client.HttpClient;
import tn.esprit.stations.client.IngestionClient;

import java.time.Duration;

@Configuration
public class IngestionClientConfig {

    @Bean
    @LoadBalanced
    WebClient.Builder ingestionWebClient(ObservationRegistry observations) {
        HttpClient http = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 3000)
                .responseTimeout(Duration.ofSeconds(5));
        return WebClient.builder().observationRegistry(observations) // l'appel garde la trace Zipkin
                .baseUrl("http://ingestion").clientConnector(new ReactorClientHttpConnector(http))
                .codecs(c -> c.defaultCodecs().maxInMemorySize(2 * 1024 * 1024));
    }

    /** Le service se connecte avec son propre compte Keycloak : le simulateur tourne sans utilisateur. */
    @Bean
    IngestionClient ingestionClient(@LoadBalanced WebClient.Builder ingestionWebClient,
                                    ReactiveClientRegistrationRepository registrations,
                                    ReactiveOAuth2AuthorizedClientService clients) {
        var token = new ServerOAuth2AuthorizedClientExchangeFilterFunction(
                new AuthorizedClientServiceReactiveOAuth2AuthorizedClientManager(registrations, clients));
        token.setDefaultClientRegistrationId("keycloak");
        WebClient client = ingestionWebClient.filter(token).build();
        return HttpServiceProxyFactory.builderFor(WebClientAdapter.create(client)).build().createClient(IngestionClient.class);
    }
}
