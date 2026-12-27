package tn.esprit.stations;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.client.IngestionClient;
import tn.esprit.stations.domain.*;
import tn.esprit.stations.messaging.MqttMeasurementConsumer;
import tn.esprit.stations.repository.*;
import tn.esprit.stations.service.SensorService;
import tn.esprit.stations.service.SimulatorService;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

/** Le service complet ; seuls la base, RabbitMQ et Ingestion sont simulés. */
@SpringBootTest
class IntegrationTests {

    @Autowired ApplicationContext context;
    @Autowired MqttMeasurementConsumer mqtt;
    @Autowired SimulatorService simulator;
    @Autowired SensorService sensorService;
    @MockitoBean StationRepository stations;
    @MockitoBean SensorRepository sensors;
    @MockitoBean MeasurementRepository measurements;
    @MockitoBean MaintenanceInterventionRepository interventions;
    @MockitoBean IngestionClient ingestion;
    @MockitoBean RabbitTemplate rabbit;

    WebTestClient anonyme, ahmed, amine, capteur;
    Station bizerte;
    Sensor vent;

    @BeforeEach
    void setUp() {
        anonyme = WebTestClient.bindToApplicationContext(context).apply(SecurityMockServerConfigurers.springSecurity()).build();
        ahmed = avecRole("admin");
        amine = avecRole("user");
        capteur = avecRole("capteur");
        bizerte = new Station("s3", "Bizerte Nord", 37.29, 9.86, "BIZ", StatutStation.EN_LIGNE);
        vent = Sensor.builder().idSensor("c5").idStation("s3").type(TypeCapteur.VENT).unite("km/h").statut(StatutStation.EN_LIGNE).build();
        when(stations.findById("s3")).thenReturn(Mono.just(bizerte));
        when(stations.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(sensors.findById(anyString())).thenReturn(Mono.empty());
        when(sensors.findById("c5")).thenReturn(Mono.just(vent));
        when(sensors.findByIdStation("s3")).thenReturn(Flux.just(vent));
        when(sensors.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(measurements.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(measurements.findByIdSensorAndTimestampAfterOrderByTimestampDesc(any(), any(), any())).thenReturn(Flux.empty());
    }

    private WebTestClient avecRole(String role) {
        return anonyme.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    private WebTestClient.ResponseSpec envoyer(WebTestClient qui, Map<String, Object> mesure) {
        return qui.post().uri("/measurements").bodyValue(mesure).exchange();
    }

    @Test
    void chacunSesDroits() {
        when(stations.findAll()).thenReturn(Flux.just(bizerte));
        when(sensors.findAll()).thenReturn(Flux.just(vent));
        when(interventions.findAll()).thenReturn(Flux.empty());
        anonyme.get().uri("/stations").exchange().expectStatus().isOk().expectBody().jsonPath("$[0].zoneId").isEqualTo("BIZ");
        anonyme.get().uri("/stations/s3/stats").exchange().expectStatus().isUnauthorized();
        anonyme.get().uri("/sensors").exchange().expectStatus().isUnauthorized();
        amine.get().uri("/sensors").exchange().expectStatus().isOk();
        amine.get().uri("/maintenance-interventions").exchange().expectStatus().isForbidden();
        ahmed.get().uri("/maintenance-interventions").exchange().expectStatus().isOk();
        amine.delete().uri("/stations/s3").exchange().expectStatus().isForbidden();
        envoyer(amine, Map.of("idSensor", "c5", "valeur", 20)).expectStatus().isForbidden();
        capteur.delete().uri("/sensors/c5").exchange().expectStatus().isForbidden();
        envoyer(capteur, Map.of("idSensor", "c5", "valeur", 20)).expectStatus().isCreated();
    }

    @Test
    void uneMesureValideEstPubliee() {
        envoyer(ahmed, Map.of("idSensor", "c5", "valeur", 85, "timestamp", "" + Instant.now().minusSeconds(60)))
                .expectStatus().isCreated().expectBody().jsonPath("$.unite").isEqualTo("km/h");
        ArgumentCaptor<Object> json = ArgumentCaptor.forClass(Object.class);
        verify(rabbit).convertAndSend(eq("meteosphere.events"), eq("measurement.received"), json.capture());
        assertThat((String) json.getValue()).contains("\"source\":\"iot\"", "\"sourceId\":\"s3\"", "\"zoneId\":\"BIZ\"",
                "\"type\":\"wind_speed\"", "\"value\":85.0", "\"unit\":\"km/h\"").containsPattern("\"timestamp\":\"20\\d\\d-.*Z\"");
        assertThat(vent.getDerniereMesure()).isNotNull();
    }

    @Test
    void uneMauvaiseMesureEstRefusee() {
        envoyer(ahmed, Map.of("idSensor", "c5", "valeur", 900)).expectStatus().isBadRequest();
        assertThat(vent.getStatut()).isEqualTo(StatutStation.HORS_LIGNE);
        assertThat(vent.getPanne()).startsWith("Valeur impossible");
        envoyer(ahmed, Map.of("idSensor", "inconnu", "valeur", 20)).expectStatus().isNotFound();
        envoyer(ahmed, Map.of("idSensor", "c5")).expectStatus().isBadRequest();
        envoyer(ahmed, Map.of("idSensor", "c5", "valeur", 20, "timestamp", "2099-01-01T00:00:00Z")).expectStatus().isBadRequest();
        bizerte.setStatut(StatutStation.EN_MAINTENANCE);
        envoyer(ahmed, Map.of("idSensor", "c5", "valeur", 20)).expectStatus().isEqualTo(HttpStatus.CONFLICT);
        verify(measurements, never()).save(any());
        verifyNoInteractions(rabbit);
    }

    @Test
    void unCapteurBloqueNEstPlusPublie() {
        when(measurements.findByIdSensorAndTimestampAfterOrderByTimestampDesc(any(), any(), any()))
                .thenReturn(Flux.fromIterable(Collections.nCopies(10, Measurement.builder().valeur(32.0).build())));
        envoyer(capteur, Map.of("idSensor", "c5", "valeur", 32)).expectStatus().isCreated();
        assertThat(vent.getPanne()).startsWith("Valeur bloquée");
        assertThat(bizerte.getStatut()).isEqualTo(StatutStation.HORS_LIGNE);
        verifyNoInteractions(rabbit);
    }

    private static Message messageMqtt(String json, String idStation) {
        MessageProperties p = new MessageProperties();
        p.setReceivedRoutingKey("meteosphere.stations." + idStation + ".measurements");
        return new Message(json.getBytes(StandardCharsets.UTF_8), p);
    }

    @Test
    void leMqttSuitLesMemesRegles() {
        mqtt.recevoir(messageMqtt("{\"idSensor\":\"c5\",\"valeur\":41.5}", "s3"));
        verify(rabbit).convertAndSend(anyString(), anyString(), contains("41.5"));
        // autre station, puis JSON cassé : ignorés sans erreur
        mqtt.recevoir(messageMqtt("{\"idSensor\":\"c5\",\"valeur\":41.5}", "s1"));
        mqtt.recevoir(messageMqtt("{cassé", "s3"));
        verify(measurements, times(1)).save(any());
    }

    @Test
    void laZoneEstVerifieeAupresDIngestion() {
        Map<String, Object> station = Map.of("nom", "Test", "latitude", 36.8, "longitude", 10.1, "zoneId", "TUN-01", "statut", "EN_LIGNE");
        when(ingestion.zone("TUN-01")).thenReturn(Mono.just(new IngestionClient.Zone("TUN", "Tunis")));
        ahmed.post().uri("/stations").bodyValue(station).exchange().expectStatus().isCreated();
        when(ingestion.zone("TUN-01")).thenReturn(Mono.error(WebClientResponseException.create(404, "", null, null, null)));
        ahmed.post().uri("/stations").bodyValue(station).exchange().expectStatus().isBadRequest();
        when(ingestion.zone("TUN-01")).thenReturn(Mono.error(WebClientResponseException.create(503, "", null, null, null)));
        ahmed.post().uri("/stations").bodyValue(station).exchange().expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        verify(stations, times(1)).save(any());
    }

    @Test
    void leSimulateurPartDeLaVraieMeteo() {
        vent.setSimule(true);
        when(sensors.findAll()).thenReturn(Flux.just(vent));
        when(ingestion.dernieresObservations()).thenReturn(Flux.just(
                new IngestionClient.Observation("TUN", "{\"current\":{\"wind_speed_10m\":99}}", Instant.now()),
                new IngestionClient.Observation("BIZ", "{\"current\":{\"wind_speed_10m\":30.0}}", Instant.now())));
        assertThat(simulator.simuler().block()).isEqualTo(1);
        ArgumentCaptor<Measurement> m = ArgumentCaptor.forClass(Measurement.class);
        verify(measurements).save(m.capture());
        assertThat(m.getValue().getValeur()).isBetween(28.5, 31.5);
        // déjà mesuré il y a moins de 5 minutes : rien à faire
        assertThat(simulator.simuler().block()).isZero();
    }

    @Test
    void unCapteurSilencieuxPasseHorsLigne() {
        vent.setDerniereMesure(Instant.now().minus(Duration.ofHours(2)));
        when(sensors.findAll()).thenReturn(Flux.just(vent));
        assertThat(sensorService.signalerSilencieux().block()).isEqualTo(1);
        assertThat(vent.getPanne()).startsWith("Silencieux depuis");
        assertThat(bizerte.getStatut()).isEqualTo(StatutStation.HORS_LIGNE);
    }

    @Test
    void lesStatistiquesSurVingtQuatreHeures() {
        Instant t = Instant.now();
        when(measurements.findByIdSensorAndTimestampAfterOrderByTimestampDesc(any(), any(), any())).thenReturn(Flux.just(
                Measurement.builder().valeur(10.0).timestamp(t).build(),
                Measurement.builder().valeur(20.0).timestamp(t.minus(Duration.ofHours(1))).build()));
        amine.get().uri("/stations/s3/stats").exchange().expectStatus().isOk().expectBody()
                .jsonPath("$[0].min").isEqualTo(10).jsonPath("$[0].max").isEqualTo(20).jsonPath("$[0].moyenne").isEqualTo(15)
                .jsonPath("$[0].disponibilite").isEqualTo(8);
    }
}
