package tn.esprit.signalements_vigilance;

import feign.FeignException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.signalements_vigilance.dto.*;
import tn.esprit.signalements_vigilance.entity.VigilanceZone;
import tn.esprit.signalements_vigilance.enums.*;
import tn.esprit.signalements_vigilance.messaging.EventConsumer;
import tn.esprit.signalements_vigilance.previsions.ForecastDto;
import tn.esprit.signalements_vigilance.previsions.PrevisionClient;
import tn.esprit.signalements_vigilance.repository.OfficialBulletinRepository;
import tn.esprit.signalements_vigilance.repository.VigilanceZoneRepository;
import tn.esprit.signalements_vigilance.service.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Securite et communications avec les autres microservices. */
@SpringBootTest
@Transactional
class IntegrationTests {

    private static final RequestPostProcessor AMINE = token(2, "user");
    private static final RequestPostProcessor SARRA = token(3, "user");
    private static final RequestPostProcessor AHMED = token(1, "admin");

    @MockitoBean RabbitTemplate rabbitTemplate;
    @MockitoBean PrevisionClient previsions;
    @Autowired WebApplicationContext context;
    @Autowired EventConsumer consumer;
    @Autowired ReportService reports;
    @Autowired CommentService comments;
    @Autowired SubscriptionService subscriptions;
    @Autowired VigilanceService vigilance;
    @Autowired NotificationService notifications;
    @Autowired OfficialBulletinRepository bulletins;
    @Autowired VigilanceZoneRepository zones;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static RequestPostProcessor token(long userId, String role) {
        return jwt().jwt(j -> j.claim("userId", userId)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requete, String corps) {
        return requete.contentType(MediaType.APPLICATION_JSON).content(corps);
    }

    private Long signalementDeSarra() {
        return reports.create(new ReportDto.Request(3L, RiskType.INONDATION, 3, "Rue inondée", null, null, "TUN-01")).id();
    }

    private VigilanceLevel niveau(String zone, RiskType type) {
        return zones.findByZoneAndTypeRisque(zone, type).map(VigilanceZone::getNiveau).orElse(null);
    }

    // ---------- Securite ----------

    @Test
    void lUtilisateurVientDuTokenPasDuCorps() throws Exception {
        String signalement = "{\"userId\":3,\"type\":\"INONDATION\",\"gravite\":3,\"zoneId\":\"Tunis\"}";
        mvc.perform(json(post("/reports"), signalement)).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/reports"), signalement).with(AMINE)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(2)).andExpect(jsonPath("$.zoneId").value("TUN"));
        mvc.perform(json(post("/reports/" + signalementDeSarra() + "/votes"), "{\"userId\":99,\"valeur\":\"CONFIRME\"}").with(AMINE))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.userId").value(2));
    }

    @Test
    void chacunNeModifieQueSesLignes() throws Exception {
        Long id = signalementDeSarra();
        Long commentaire = comments.add(id, new CommentDto.Request(3L, null, "À vérifier")).id();
        Long abonnement = subscriptions.create(new SubscriptionDto.Request(3L, "TUN", null, null, null)).id();
        String corps = "{\"type\":\"INONDATION\",\"gravite\":4,\"zoneId\":\"TUN\"}";

        mvc.perform(json(put("/reports/" + id), corps).with(AMINE)).andExpect(status().isForbidden());
        mvc.perform(delete("/reports/" + id).with(AMINE)).andExpect(status().isForbidden());
        mvc.perform(json(post("/reports/" + id + "/photos"), "{\"url\":\"x.jpg\"}").with(AMINE)).andExpect(status().isForbidden());
        mvc.perform(delete("/comments/" + commentaire).with(AMINE)).andExpect(status().isForbidden());
        mvc.perform(delete("/subscriptions/" + abonnement).with(AMINE)).andExpect(status().isForbidden());
        mvc.perform(json(patch("/reports/" + id + "/status"), "{\"statut\":\"VALIDE\"}").with(SARRA)).andExpect(status().isForbidden());
        // meme en demandant ceux d'un autre, un utilisateur ne voit que ses abonnements
        mvc.perform(get("/subscriptions?userId=3").with(AMINE)).andExpect(jsonPath("$.totalElements").value(0));

        mvc.perform(json(put("/reports/" + id), corps).with(SARRA)).andExpect(status().isOk());
        mvc.perform(json(put("/reports/" + id), corps).with(AHMED)).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(3)); // corrige par l'admin, l'auteur reste le meme
        mvc.perform(delete("/reports/" + id).with(AHMED)).andExpect(status().isNoContent());
        mvc.perform(delete("/reports/" + id).with(AMINE)).andExpect(status().isNotFound());
    }

    @Test
    void swaggerPasseParLeGatewayAvecUnToken() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(jsonPath("$.servers[0].url").value("/api"))
                .andExpect(jsonPath("$.components.securitySchemes.bearer-jwt.scheme").value("bearer"))
                // codes d'erreur : liste publique, vote ouvert a tout compte, statut reserve a l'admin
                .andExpect(jsonPath("$.paths['/reports'].get.responses['401']").doesNotExist())
                .andExpect(jsonPath("$.paths['/reports/{id}/votes'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/reports/{id}/votes'].post.responses['403']").doesNotExist())
                .andExpect(jsonPath("$.paths['/reports/{id}/status'].patch.responses['403']").exists());
    }

    // ---------- Synchrone : Previsions ----------

    @Test
    void unSignalementEstCompareAuxPrevisions() throws Exception {
        String url = "/reports/" + signalementDeSarra() + "/verification";
        when(previsions.findAll()).thenReturn(List.of(new ForecastDto(LocalDateTime.now(), "HORAIRE", 15.0, 20.0, 12.0,
                new ForecastDto.CityDto("Tunis", "TUN"))));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.resultat").value("CONFIRME"));

        when(previsions.findAll()).thenThrow(mock(FeignException.class));
        mvc.perform(get(url)).andExpect(status().isServiceUnavailable());
    }

    // ---------- Asynchrone : messages recus ----------

    @Test
    void uneTempetePrevueMetLaZoneEnRougePuisLeNiveauRedescend() {
        subscriptions.create(new SubscriptionDto.Request(2L, "TUN", null, null, null));
        subscriptions.create(new SubscriptionDto.Request(2L, "TUN", RiskType.VENT_FORT, null, null));
        String tempete = """
                {"ville":"Tunis","zoneId":"TUN","typePrevision":"HORAIRE","dateCible":"%s","temperature":12,"vitesseVent":%s,"precipitation":2}
                """;
        LocalDateTime bientot = LocalDateTime.now().plusHours(2).withNano(0);
        consumer.recevoir(tempete.formatted(LocalDateTime.now().plusDays(3).withNano(0), 90), "forecast.updated");
        assertThat(niveau("TUN", RiskType.VENT_FORT)).isNull();

        consumer.recevoir(tempete.formatted(bientot, 90), "forecast.updated");
        consumer.recevoir(tempete.formatted(bientot, 65), "forecast.updated");
        assertThat(niveau("TUN", RiskType.VENT_FORT)).isEqualTo(VigilanceLevel.ROUGE);
        assertThat(bulletins.count()).isEqualTo(1);
        assertThat(notifications.recent(2L, 10)).hasSize(1).allMatch(n -> !n.lue());
        verify(rabbitTemplate).convertAndSend(eq("meteosphere.events"), eq("vigilance.level.changed"),
                (Object) contains("\"nouveauNiveau\":\"ROUGE\""));

        // la tempete est passee : la tache planifiee remet la zone au vert
        em.flush();
        jdbc.update("update vigilance_zones set mis_a_jour = ?", LocalDateTime.now().minusHours(2));
        em.clear();
        vigilance.suivreLesEcheances();
        assertThat(niveau("TUN", RiskType.VENT_FORT)).isEqualTo(VigilanceLevel.ROUGE);
        jdbc.update("update official_bulletins set valide_jusqua = ?", LocalDateTime.now().minusHours(1));
        jdbc.update("update vigilance_zones set mis_a_jour = ?", LocalDateTime.now().minusHours(2));
        em.clear();
        vigilance.suivreLesEcheances();
        assertThat(niveau("TUN", RiskType.VENT_FORT)).isEqualTo(VigilanceLevel.VERT);
    }

    @Test
    void lAirDangereuxPuisNormalChangeLaVigilance() {
        String air = "{\"zoneId\":23,\"zone\":\"%s\",\"polluant\":\"%s\",\"nouveauNiveau\":\"%s\"}";
        consumer.recevoir(air.formatted("Gabès", "PM2.5", "DANGEREUX"), "air.quality.changed");
        assertThat(niveau("GAB", RiskType.POLLUTION)).isEqualTo(VigilanceLevel.ROUGE);
        consumer.recevoir(air.formatted("Gabès", "O3", "BON"), "air.quality.changed");
        assertThat(niveau("GAB", RiskType.POLLUTION)).isEqualTo(VigilanceLevel.ROUGE);
        consumer.recevoir(air.formatted("Gabès", "PM2.5", "BON"), "air.quality.changed");
        assertThat(niveau("GAB", RiskType.POLLUTION)).isEqualTo(VigilanceLevel.VERT);
        consumer.recevoir(air.formatted("Ma maison", "PM2.5", "DANGEREUX"), "air.quality.changed");
        assertThat(zones.count()).isEqualTo(1);
    }

    @Test
    void capteurEtDemandeDAide() {
        subscriptions.create(new SubscriptionDto.Request(2L, "TOZ", null, null, null));
        consumer.recevoir("{\"zoneId\":\"TOZ-01\",\"type\":\"temperature\",\"value\":46,\"timestamp\":\"" + Instant.now() + "\"}",
                "measurement.received");
        assertThat(niveau("TOZ", RiskType.CANICULE)).isEqualTo(VigilanceLevel.ROUGE);
        consumer.recevoir("{\"zoneId\":\"TOZ\",\"type\":\"wind_speed\",\"value\":65,\"timestamp\":\"" + Instant.now() + "\"}",
                "measurement.received");
        assertThat(niveau("TOZ", RiskType.VENT_FORT)).isEqualTo(VigilanceLevel.ORANGE);

        notifications.clear();
        String aide = "{\"idRequest\":1,\"userId\":%d,\"zoneId\":\"TOZ\",\"typeAide\":\"HEBERGEMENT\",\"urgence\":\"%s\"}";
        consumer.recevoir(aide.formatted(9, "FAIBLE"), "help.requested");
        consumer.recevoir(aide.formatted(2, "CRITIQUE"), "help.requested"); // sa propre demande
        assertThat(notifications.recent(2L, 10)).isEmpty();
        consumer.recevoir(aide.formatted(9, "CRITIQUE"), "help.requested");
        assertThat(notifications.recent(2L, 10)).hasSize(1);
    }

    @Test
    void messagesIllisiblesIgnores() {
        for (String message : List.of("pas du json", "null", "[]", "{}", "{\"dateCible\":\"demain\"}")) {
            for (String cle : List.of("forecast.updated", "air.quality.changed", "measurement.received", "help.requested", "autre")) {
                consumer.recevoir(message, cle);
            }
        }
        assertThat(zones.count()).isZero();
    }
}
