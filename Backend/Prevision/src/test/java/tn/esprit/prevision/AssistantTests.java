package tn.esprit.prevision;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.prevision.domain.*;
import tn.esprit.prevision.domain.enums.TypePrevision;
import tn.esprit.prevision.repository.*;
import tn.esprit.prevision.service.*;

/** Assistant météo avec une clé fictive et Gemini injoignable : le disjoncteur s'ouvre et les réponses continuent. */
@SpringBootTest(properties = {"gemini.url=http://localhost:1", "gemini.api.key=fictive", "gemini.modeles=a,b",
        "resilience4j.circuitbreaker.configs.default.minimum-number-of-calls=3"})
class AssistantTests {

    @MockitoBean private RabbitTemplate rabbitTemplate;
    @Autowired private WebApplicationContext context;
    @Autowired private CircuitBreakerRegistry disjoncteurs;
    @Autowired private ICityService cityService;
    @Autowired private IForecastService forecastService;
    @Autowired private IForecastRepository forecastRepository;
    @Autowired private ICityRepository cityRepository;
    @Autowired private IWeatherConditionRepository conditionRepository;
    private MockMvc mockMvc;
    private Long tunis;

    @BeforeEach
    void donnees() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        forecastRepository.deleteAll();
        cityRepository.deleteAll();
        tunis = prevoir("Tunis", 1, 14, 6, 20, "RAIN");
        prevoir("Gabès", 1, 22, 0, 15, "SUN");
        prevoir("Bizerte", 2, 13, 0, 65, "CLOUD");
    }

    private Long prevoir(String ville, int dansJours, double temperature, double pluie, double vent, String code) {
        City c = new City();
        c.setNom(ville);
        c = cityService.create(c);
        WeatherCondition condition = new WeatherCondition();
        condition.setCode(code);
        condition.setLibelle(code);
        Forecast f = new Forecast();
        f.setTypePrevision(TypePrevision.JOURNALIERE);
        f.setDateCible(LocalDate.now().plusDays(dansJours).atTime(12, 0));
        f.setTemperature(temperature);
        f.setPrecipitation(pluie);
        f.setVitesseVent(vent);
        f.setCity(c);
        f.setWeatherCondition(conditionRepository.save(condition));
        forecastService.create(f);
        return c.getIdCity();
    }

    private ResultActions demander(String utilisateur, String question) throws Exception {
        return mockMvc.perform(post("/weather-assistant").contentType("application/json")
                .content("{\"question\":\"" + question + "\",\"cityId\":" + tunis + "}")
                .with(jwt().jwt(j -> j.subject(utilisateur))));
    }

    @Test
    void repondAvecLesVraiesPrevisionsMemeSansGemini() throws Exception {
        demander("amine", "Fera-t-il beau demain à Gabes ?").andExpect(status().isOk())
                .andExpect(jsonPath("$.parIa").value(false))
                .andExpect(jsonPath("$.texte", allOf(startsWith("Oui, il fera beau. Gabès"), containsString("22 °C"))));
        // aucune ville citée : celle de l'écran
        demander("amine", "Dois-je prendre un parapluie demain ?")
                .andExpect(jsonPath("$.texte", startsWith("Oui, prévoyez un parapluie. Tunis")));
        demander("amine", "Y aura-t-il du vent après-demain à Bizerte ?")
                .andExpect(jsonPath("$.texte", startsWith("Oui, vent fort")));
        demander("amine", "Quel temps dans 30 jours ?").andExpect(jsonPath("$.texte", containsString("7 prochains jours")));

        assertEquals(CircuitBreaker.State.OPEN, disjoncteurs.circuitBreaker("gemini").getState());
    }

    @Test
    void demandeUneConnexionEtLimiteLesQuestions() throws Exception {
        mockMvc.perform(post("/weather-assistant").contentType("application/json").content("{\"question\":\"Demain ?\"}"))
                .andExpect(status().isUnauthorized());
        demander("sarra", "?").andExpect(status().isBadRequest());
        for (int i = 0; i < 10; i++) {
            demander("sarra", "Et demain ?").andExpect(status().isOk());
        }
        demander("sarra", "Et demain ?").andExpect(status().isBadRequest());
        demander("ahmed", "Et demain ?").andExpect(status().isOk());
    }
}
