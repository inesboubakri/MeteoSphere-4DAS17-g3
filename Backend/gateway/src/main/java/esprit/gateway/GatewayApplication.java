package esprit.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
@LoadBalancerClient(name = "AIR-ET-SANTE", configuration = AirEtSanteLoadBalancerConfig.class)
public class GatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(GatewayApplication.class, args);
	}
	@Bean //
	public RouteLocator gatewayRoutes(RouteLocatorBuilder builder){
		//EUREKA + Gateway
		//roundRobin: LoadBalancer
		return builder.routes()
				.route("AirEtSante", r->r.path("/api/air-zones/**", "/api/air-readings/**",
								"/api/pollutants/**", "/api/pollution-sources/**",
								"/api/health-advices/**", "/api/sensitivity-caches/**",
								"/api/air-alerts/**", "/api/air-assistant/**", "/api/scheduled-tasks/**",
								"/api/v3/api-docs/**")
						.uri("lb://AIR-ET-SANTE") )
				.route("Prevision", r->r.path("/api/forecasts/**", "/api/cities/**",
								"/api/forecast-models/**", "/api/weather-conditions/**",
								"/api/forecast-accuracies/**")
						.uri("lb://PREVISION") )
				.build();
	}
}
