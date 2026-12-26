package tn.esprit.prevision;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import feign.RequestTemplate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.prevision.feignClient.TokenInterceptor;

/** Droits du cahier des charges : visiteur, USER et ADMIN. */
@SpringBootTest
class SecurityTests {

    private static final String VILLE = "{\"nom\":\"Gabes\",\"pays\":\"Tunisie\",\"zoneId\":\"GAB\"}";

    @Autowired private WebApplicationContext context;
    private MockMvc mockMvc;

    @BeforeEach
    void securite() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void lesDonneesPubliquesSeLisentSansToken() throws Exception {
        for (String url : List.of("/cities", "/forecasts", "/weather-conditions", "/actuator/health", "/swagger-ui/index.html")) {
            mockMvc.perform(get(url)).andExpect(status().isOk());
        }
    }

    @Test
    void leResteDemandeLeRoleAdmin() throws Exception {
        for (String url : List.of("/forecast-models", "/forecast-accuracies", "/forecast-corrections")) {
            mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
            mockMvc.perform(get(url).with(role("user"))).andExpect(status().isForbidden());
            mockMvc.perform(get(url).with(role("admin"))).andExpect(status().isOk());
        }
        for (String url : List.of("/forecasts/import", "/forecast-accuracies/recalculate?cityId=1&modelId=1")) {
            mockMvc.perform(post(url)).andExpect(status().isUnauthorized());
            mockMvc.perform(post(url).with(role("user"))).andExpect(status().isForbidden());
        }
        mockMvc.perform(post("/cities").contentType("application/json").content(VILLE)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/cities").contentType("application/json").content(VILLE).with(role("user"))).andExpect(status().isForbidden());
        mockMvc.perform(post("/cities").contentType("application/json").content(VILLE).with(role("admin"))).andExpect(status().isCreated());
    }

    @Test
    void leTokenEstTransmisAIngestion() {
        RequestTemplate requete = new RequestTemplate();
        new TokenInterceptor().apply(requete);
        assertTrue(requete.headers().isEmpty(), "sans utilisateur connecté, rien n'est ajouté");
        try {
            Jwt jeton = Jwt.withTokenValue("abc").header("alg", "none").subject("ahmed").build();
            SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jeton));
            new TokenInterceptor().apply(requete);
            assertEquals(List.of("Bearer abc"), List.copyOf(requete.headers().get("Authorization")));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
