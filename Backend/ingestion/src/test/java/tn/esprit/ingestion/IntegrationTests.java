package tn.esprit.ingestion;

import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.ingestion.client.AirSanteClient;
import tn.esprit.ingestion.client.OpenMeteoClient;
import tn.esprit.ingestion.domain.IngestionJob;
import tn.esprit.ingestion.domain.MonitoredZone;
import tn.esprit.ingestion.domain.Provider;
import tn.esprit.ingestion.domain.RawObservation;
import tn.esprit.ingestion.messaging.CollectionRequestConsumer;
import tn.esprit.ingestion.repository.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sécurité et communications. MongoDB, Open-Meteo, Air & Santé et RabbitMQ sont simulés. */
@SpringBootTest
class IntegrationTests {

    private static final RequestPostProcessor AMINE = jwt().authorities(new SimpleGrantedAuthority("ROLE_user"));
    private static final RequestPostProcessor AHMED = jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"));
    private static final Provider SOURCE = new Provider("open-meteo", "Open-Meteo", "https://api.open-meteo.com", "OPEN_METEO", 1800, true);
    private static final String METEO = "{\"current\":{\"temperature_2m\":12.4,\"relative_humidity_2m\":70,\"wind_speed_10m\":85,\"precipitation\":0}}";

    @MockitoBean RabbitTemplate rabbitTemplate;
    @MockitoBean AirSanteClient airSante;
    @MockitoBean OpenMeteoClient openMeteo;
    @MockitoBean ProviderRepository providers;
    @MockitoBean MonitoredZoneRepository zones;
    @MockitoBean IngestionJobRepository jobs;
    @MockitoBean RawObservationRepository observations;
    @MockitoBean IngestionErrorRepository errors;
    @Autowired CollectionRequestConsumer consumer;
    @Autowired WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(openMeteo.getTypeApi()).thenReturn("OPEN_METEO");
        when(openMeteo.collect(any(), any())).thenReturn(METEO);
        when(providers.findByActifTrue()).thenReturn(List.of(SOURCE));
        when(providers.findById("open-meteo")).thenReturn(Optional.of(SOURCE));
        when(zones.findByActifTrue()).thenReturn(List.of(new MonitoredZone("TUN", "Tunis", 36.81, 10.18, true)));
        when(jobs.save(any())).thenAnswer(i -> i.getArgument(0));
        when(observations.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void unUtilisateurLitEtSeulLAdminModifie() throws Exception {
        String source = "{\"nom\":\"Test\",\"urlBase\":\"https://x.tn\",\"typeApi\":\"OPEN_METEO\",\"frequenceSecondes\":600,\"actif\":true}";
        mvc.perform(get("/raw-observations/latest")).andExpect(status().isUnauthorized());
        for (String url : List.of("/raw-observations/latest", "/raw-observations/zone/TUN", "/monitored-zones", "/airsante/pollutants")) {
            mvc.perform(get(url).with(AMINE)).andExpect(status().isOk());
        }
        for (String url : List.of("/providers", "/ingestion-jobs", "/ingestion-errors", "/raw-observations")) {
            mvc.perform(get(url).with(AMINE)).andExpect(status().isForbidden());
            mvc.perform(get(url).with(AHMED)).andExpect(status().isOk());
        }
        mvc.perform(post("/providers").contentType(MediaType.APPLICATION_JSON).content(source).with(AMINE)).andExpect(status().isForbidden());
        mvc.perform(post("/providers").contentType(MediaType.APPLICATION_JSON).content(source).with(AHMED)).andExpect(status().isCreated());
        mvc.perform(post("/providers").contentType(MediaType.APPLICATION_JSON).content(source.replace("600", "10")).with(AHMED))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/ingestion-jobs/launch/open-meteo").with(AMINE)).andExpect(status().isForbidden());
    }

    @Test
    void chaqueMesureEstPublieeAvecLeCodeDeLaZone() throws Exception {
        mvc.perform(post("/ingestion-jobs/launch/open-meteo").with(AHMED)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("SUCCES")).andExpect(jsonPath("$.nbObservations").value(1));

        ArgumentCaptor<RawObservation> observation = ArgumentCaptor.forClass(RawObservation.class);
        verify(observations).save(observation.capture());
        assertThat(observation.getValue().getTemperature()).isEqualTo(12.4);
        ArgumentCaptor<Object> messages = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate, times(4)).convertAndSend(eq("meteosphere.events"), eq("measurement.received"), messages.capture());
        assertThat(messages.getAllValues()).allMatch(m -> m.toString().contains("\"zoneId\":\"TUN\""))
                .anyMatch(m -> m.toString().contains("\"type\":\"wind_speed\",\"value\":85.0"));
    }

    @Test
    void previsionsDemandeUneCollecteSaufSiElleEstRecente() {
        String demande = "{\"action\":\"START_COLLECTION\",\"demandeur\":\"prevision\"}";
        for (String message : List.of("illisible", "null", "{}", "{\"action\":\"AUTRE\"}")) {
            consumer.consume(message);
        }
        verify(openMeteo, never()).collect(any(), any());
        consumer.consume(demande);
        verify(openMeteo).collect(any(), any());

        when(jobs.findTopByIdProviderOrderByDateDebutDesc("open-meteo"))
                .thenReturn(Optional.of(IngestionJob.builder().dateDebut(Instant.now().minusSeconds(60)).build()));
        consumer.consume(demande);
        verify(openMeteo).collect(any(), any());
    }

    @Test
    void unePanneNEstEnregistreeQuUneFois() throws Exception {
        MonitoredZone zone = new MonitoredZone("TUN", "Tunis", 36.81, 10.18, true);
        when(zones.findByActifTrue()).thenReturn(List.of(zone, zone, zone));
        when(openMeteo.collect(any(), any())).thenThrow(new ResourceAccessException("coupé"));
        mvc.perform(post("/ingestion-jobs/launch/open-meteo").with(AHMED)).andExpect(jsonPath("$.statut").value("ECHEC"));
        verify(openMeteo).collect(any(), any());
        verify(errors).save(any());

        reset(errors);
        doThrow(new IllegalStateException("clé absente")).when(openMeteo).collect(any(), any());
        mvc.perform(post("/ingestion-jobs/launch/open-meteo").with(AHMED)).andExpect(jsonPath("$.statut").value("ECHEC"));
        verify(errors).save(any());
    }

    @Test
    void uneZoneSeVerifieEtAirEstAppele() throws Exception {
        when(zones.findById("TUN")).thenReturn(Optional.of(new MonitoredZone("TUN", "Tunis", 36.81, 10.18, true)));
        mvc.perform(get("/monitored-zones/TUN-01").with(AMINE)).andExpect(status().isOk()).andExpect(jsonPath("$.nom").value("Tunis"));
        mvc.perform(get("/monitored-zones/XXX").with(AMINE)).andExpect(status().isNotFound());

        when(airSante.getPollutants()).thenThrow(mock(FeignException.class));
        mvc.perform(get("/airsante/pollutants").with(AMINE)).andExpect(status().isServiceUnavailable());
    }
}
