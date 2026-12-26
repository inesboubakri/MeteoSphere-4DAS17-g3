package tn.esprit.planificateurdevoyage;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import feign.Request;
import feign.codec.DecodeException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.planificateurdevoyage.config.RabbitMQConfig;
import tn.esprit.planificateurdevoyage.consumer.MeteoEventsConsumer;
import tn.esprit.planificateurdevoyage.domain.Activity;
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;
import tn.esprit.planificateurdevoyage.domain.PackingItem;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.TripActivity;
import tn.esprit.planificateurdevoyage.domain.TripAlert;
import tn.esprit.planificateurdevoyage.domain.TripStop;
import tn.esprit.planificateurdevoyage.domain.enums.ActivityType;
import tn.esprit.planificateurdevoyage.domain.enums.DestinationType;
import tn.esprit.planificateurdevoyage.domain.enums.TripActivityStatus;
import tn.esprit.planificateurdevoyage.domain.enums.TripStatus;
import tn.esprit.planificateurdevoyage.feignClient.PrevisionClient;
import tn.esprit.planificateurdevoyage.feignClient.RefugeClient;
import tn.esprit.planificateurdevoyage.repository.IDestinationClimateRepository;
import tn.esprit.planificateurdevoyage.repository.IPackingItemRepository;
import tn.esprit.planificateurdevoyage.repository.ITripActivityRepository;
import tn.esprit.planificateurdevoyage.repository.ITripAlertRepository;
import tn.esprit.planificateurdevoyage.repository.ITripRepository;
import tn.esprit.planificateurdevoyage.repository.ITripStopRepository;
import tn.esprit.planificateurdevoyage.service.impl.AppelsProteges;
import tn.esprit.planificateurdevoyage.web.dto.CityDto;
import tn.esprit.planificateurdevoyage.web.dto.ForecastDto;
import tn.esprit.planificateurdevoyage.web.dto.ShelterDto;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests des communications OpenFeign (PREVISION, REFUGES) et RabbitMQ (exchange meteosphere.events). */
@SpringBootTest(properties = "resilience4j.circuitbreaker.configs.default.minimum-number-of-calls=3")
@WithMockUser(authorities = "ROLE_admin")
class CommunicationTests {

    @MockitoBean private PrevisionClient previsionClient;
    @MockitoBean private RefugeClient refugeClient;
    @MockitoBean private RabbitTemplate rabbitTemplate;
    @MockitoBean private JwtDecoder jwtDecoder;

    @Autowired private WebApplicationContext context;
    @Autowired private MeteoEventsConsumer consumer;

    @MockitoBean private ITripAlertRepository tripAlertRepository;
    @Autowired private AppelsProteges appels;
    @Autowired private CircuitBreakerRegistry disjoncteurs;

    @MockitoBean private ITripRepository tripRepository;
    @MockitoBean private ITripStopRepository tripStopRepository;
    @MockitoBean private ITripActivityRepository tripActivityRepository;
    @MockitoBean private IPackingItemRepository packingItemRepository;
    @MockitoBean private IDestinationClimateRepository climateRepository;

    private MockMvc mockMvc;
    private Trip trip;
    private Destination tunis;
    private TripStop stop;
    private TripActivity outdoorActivity;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        // chaque test repart d'un disjoncteur fermé et d'une mémoire vide
        disjoncteurs.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        ReflectionTestUtils.setField((Object) AopTestUtils.getTargetObject(appels), "dernieresPrevisions", null);

        tunis = Destination.builder()
                .id("dest-tunis")
                .nom("Tunis")
                .pays("Tunisie")
                .type(DestinationType.VILLE)
                .latitude(36.8065)
                .longitude(10.1815)
                .build();

        trip = Trip.builder()
                .id("trip-1")
                .userId("user-1")
                .titre("Week-end à Tunis")
                .dateDebut(LocalDate.of(2026, 12, 26))
                .dateFin(LocalDate.of(2026, 12, 28))
                .statut(TripStatus.PLANIFIE)
                .nbVoyageurs(2)
                .scoreMeteo(85.0)
                .build();

        stop = TripStop.builder()
                .id("stop-1")
                .trip(trip)
                .destination(tunis)
                .arrivee(LocalDate.of(2026, 12, 26))
                .depart(LocalDate.of(2026, 12, 28))
                .ordre(1)
                .build();

        Activity balade = Activity.builder()
                .id("act-ext")
                .nom("Visite Médina")
                .type(ActivityType.EXTERIEUR)
                .pluieMax(3.0)
                .ventMax(35.0)
                .build();

        Activity musee = Activity.builder()
                .id("act-int")
                .nom("Musée du Bardo")
                .type(ActivityType.INTERIEUR)
                .build();

        outdoorActivity = TripActivity.builder()
                .id("ta-1")
                .stop(stop)
                .activity(balade)
                .alternativePluie(musee)
                .statut(TripActivityStatus.PLANIFIEE)
                .build();

        when(tripRepository.findById("trip-1")).thenReturn(Optional.of(trip));
        when(tripRepository.findAll()).thenReturn(List.of(trip));
        when(tripRepository.save(any(Trip.class))).thenAnswer(inv -> inv.getArgument(0));
        when(tripStopRepository.findByTripIdOrderByOrdreAsc("trip-1")).thenReturn(List.of(stop));
        when(tripActivityRepository.findByStopId("stop-1")).thenReturn(List.of(outdoorActivity));
        when(tripActivityRepository.save(any(TripActivity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(packingItemRepository.findByTripId("trip-1")).thenReturn(List.of());
        when(packingItemRepository.save(any(PackingItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(climateRepository.findByDestinationIdOrderByMoisAsc("dest-tunis")).thenReturn(List.of(
                DestinationClimate.builder().id("c-12").mois(12).temperatureMoyenne(13.0).pluieMoyenne(45.0).build()
        ));
    }

    // ------------------------------------------------------------- OpenFeign

    @Test
    void meteoDuVoyageFiltreParDestinationEtDates() throws Exception {
        ForecastDto tunisForecast = new ForecastDto(
                1L, LocalDateTime.of(2026, 12, 25, 12, 0), LocalDateTime.of(2026, 12, 27, 12, 0),
                "JOURNALIERE", 18.0, 17.5, 65.0, 15.0, 1015.0, 0.0,
                new CityDto(1L, "Tunis", "TN", 36.8, 10.18, "TUN"));
        ForecastDto sfaxForecast = new ForecastDto(
                2L, LocalDateTime.of(2026, 12, 25, 12, 0), LocalDateTime.of(2026, 12, 27, 12, 0),
                "JOURNALIERE", 22.0, 22.0, 50.0, 10.0, 1018.0, 0.0,
                new CityDto(2L, "Sfax", "TN", 34.74, 10.76, "SFX"));

        when(previsionClient.findAllForecasts()).thenReturn(List.of(tunisForecast, sfaxForecast));

        mockMvc.perform(get("/trips/trip-1/weather"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].city.nom").value("Tunis"));
    }

    @Test
    void abrisProchesFiltreParDistanceEtStatutOuvert() throws Exception {
        ShelterDto proche = new ShelterDto(1L, "Abri Centre Tunis", 36.81, 10.19, "TUN", 200, 120, true);
        ShelterDto ferme = new ShelterDto(2L, "Abri Fermé", 36.80, 10.18, "TUN", 100, 0, false);
        ShelterDto loin = new ShelterDto(3L, "Abri Sfax", 34.74, 10.76, "SFX", 150, 80, true);

        when(refugeClient.findAllShelters()).thenReturn(List.of(proche, ferme, loin));

        mockMvc.perform(get("/trips/trip-1/nearby-shelters?maxDistanceKm=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nom").value("Abri Centre Tunis"));
    }

    @Test
    void erreursFeignSontTraduitesEn404_502_503() throws Exception {
        Request req = Request.create(Request.HttpMethod.GET, "http://PREVISION/api/forecasts",
                Map.of(), null, StandardCharsets.UTF_8, null);

        when(previsionClient.findAllForecasts()).thenThrow(new FeignException.NotFound("absent", req, null, null));
        mockMvc.perform(get("/trips/trip-1/weather")).andExpect(status().isNotFound());

        reset(previsionClient);
        when(previsionClient.findAllForecasts()).thenThrow(new DecodeException(200, "JSON invalide", req));
        mockMvc.perform(get("/trips/trip-1/weather")).andExpect(status().isBadGateway());

        reset(previsionClient);
        when(previsionClient.findAllForecasts()).thenThrow(new FeignException.ServiceUnavailable("arrêté", req, null, null));
        mockMvc.perform(get("/trips/trip-1/weather")).andExpect(status().isServiceUnavailable());
    }

    @Test
    void previsionsArreteDonneLaDerniereReponseConnuePuisNEstPlusAppele() throws Exception {
        when(previsionClient.findAllForecasts()).thenReturn(List.of(new ForecastDto(
                1L, LocalDateTime.of(2026, 12, 25, 12, 0), LocalDateTime.of(2026, 12, 27, 12, 0),
                "JOURNALIERE", 18.0, 17.5, 65.0, 15.0, 1015.0, 0.0,
                new CityDto(1L, "Tunis", "TN", 36.8, 10.18, "TUN"))));
        mockMvc.perform(get("/trips/trip-1/weather")).andExpect(status().isOk());

        reset(previsionClient);
        Request req = Request.create(Request.HttpMethod.GET, "http://PREVISION/api/forecasts",
                Map.of(), null, StandardCharsets.UTF_8, null);
        when(previsionClient.findAllForecasts()).thenThrow(new FeignException.ServiceUnavailable("arrêté", req, null, null));
        for (int i = 0; i < 6; i++) {
            mockMvc.perform(get("/trips/trip-1/weather")).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].city.nom").value("Tunis"));
        }
        assertEquals(CircuitBreaker.State.OPEN, disjoncteurs.circuitBreaker("prevision").getState());
        verify(previsionClient, atMost(5)).findAllForecasts();
    }

    // ------------------------------------------------------------- Métier + Plan B + Producer

    @Test
    void evaluationMeteoActivePlanBEtPublieAlerte() throws Exception {
        ForecastDto orage = new ForecastDto(
                1L, LocalDateTime.of(2026, 12, 25, 12, 0), LocalDateTime.of(2026, 12, 27, 12, 0),
                "JOURNALIERE", 11.0, 10.5, 90.0, 48.0, 998.0, 18.0,
                new CityDto(1L, "Tunis", "TN", 36.8, 10.18, "TUN"));
        when(previsionClient.findAllForecasts()).thenReturn(List.of(orage));

        mockMvc.perform(post("/trips/trip-1/evaluate-weather"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerteDeclenchee").value(true))
                .andExpect(jsonPath("$.activitesRemplacees.length()").value(1))
                .andExpect(jsonPath("$.activitesRemplacees[0].statut").value("REMPLACEE"));

        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate).convertAndSend(eq(RabbitMQConfig.EXCHANGE), eq(RabbitMQConfig.TRIP_WEATHER_ALERT),
                (Object) message.capture());
        assertTrue(message.getValue().contains("\"typeAlerte\":\"METEO_DEGRADEE\""), message.getValue());
        assertTrue(message.getValue().contains("\"tripId\":\"trip-1\""), message.getValue());
    }

    @Test
    void generationValiseFonctionneMemeSiPrevisionEstIndisponible() throws Exception {
        Request req = Request.create(Request.HttpMethod.GET, "http://PREVISION/api/forecasts",
                Map.of(), null, StandardCharsets.UTF_8, null);
        when(previsionClient.findAllForecasts()).thenThrow(new FeignException.ServiceUnavailable("down", req, null, null));

        mockMvc.perform(post("/trips/trip-1/generate-packing-list"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[?(@.objet == 'Imperméable')]").exists())
                .andExpect(jsonPath("$[?(@.objet == 'Veste chaude')]").exists());
    }

    @Test
    void panneRabbitNeBloquePasEvaluation() throws Exception {
        ForecastDto orage = new ForecastDto(
                1L, LocalDateTime.of(2026, 12, 25, 12, 0), LocalDateTime.of(2026, 12, 27, 12, 0),
                "JOURNALIERE", 10.0, 10.0, 90.0, 45.0, 998.0, 15.0,
                new CityDto(1L, "Tunis", "TN", 36.8, 10.18, "TUN"));
        when(previsionClient.findAllForecasts()).thenReturn(List.of(orage));
        doThrow(new AmqpConnectException(new RuntimeException("RabbitMQ arrêté")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

        mockMvc.perform(post("/trips/trip-1/evaluate-weather"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerteDeclenchee").value(true));
    }

    // ------------------------------------------------------------- RabbitMQ Consumers

    @Test
    void consumerPrevisionSevereDeclencheAlerte() {
        consumer.recevoirPrevision("""
                {"cause":"IMPORT","idForecast":10,"cityId":1,"ville":"Tunis","zoneId":"TUN","typePrevision":"HORAIRE","dateCible":"2026-12-27T12:00:00","temperature":12.0,"vitesseVent":50.0,"precipitation":15.0,"timestamp":"2026-12-25T10:00:00Z"}
                """);
        verify(rabbitTemplate).convertAndSend(eq(RabbitMQConfig.EXCHANGE), eq(RabbitMQConfig.TRIP_WEATHER_ALERT),
                (Object) contains("\"typeAlerte\":\"FORECAST_UPDATED\""));
        // l'alerte est aussi gardée pour la cloche du propriétaire du voyage
        verify(tripAlertRepository).save(argThat(a -> "user-1".equals(a.getUserId()) && !a.isLue()
                && "FORECAST_UPDATED".equals(a.getTypeAlerte()) && "Tunis".equals(a.getDestination())));
    }

    @Test
    void uneAlertePasEncoreLueEstMiseAJourAuLieuDEtreRepetee() {
        TripAlert ancienne = TripAlert.builder().id("a-1").severite("JAUNE").build();
        when(tripAlertRepository.findFirstByTripIdAndTypeAlerteAndLueFalse("trip-1", "FORECAST_UPDATED"))
                .thenReturn(Optional.of(ancienne));
        consumer.recevoirPrevision("""
                {"ville":"Tunis","zoneId":"TUN","temperature":12.0,"vitesseVent":80.0,"precipitation":30.0}
                """);
        verify(tripAlertRepository).save(argThat(a -> "a-1".equals(a.getId()) && !"JAUNE".equals(a.getSeverite())));
    }

    @Test
    void consumerVigilanceOrangeEtQualiteAirMauvaiseDeclenchentAlertes() {
        consumer.recevoirVigilance("""
                {"zoneId":"TUN-01","type":"INONDATION","ancienNiveau":"JAUNE","nouveauNiveau":"ORANGE","indice":72}
                """);
        consumer.recevoirQualiteAir("""
                {"zoneId":23,"zone":"Tunis","polluant":"PM2.5","concentration":85.0,"unite":"µg/m3","ancienNiveau":"BON","nouveauNiveau":"MAUVAIS","dateMesure":"2026-12-25T10:05:00"}
                """);

        verify(rabbitTemplate).convertAndSend(eq(RabbitMQConfig.EXCHANGE), eq(RabbitMQConfig.TRIP_WEATHER_ALERT),
                (Object) contains("\"typeAlerte\":\"VIGILANCE_ORANGE\""));
        verify(rabbitTemplate).convertAndSend(eq(RabbitMQConfig.EXCHANGE), eq(RabbitMQConfig.TRIP_WEATHER_ALERT),
                (Object) contains("(INONDATION)"));
        verify(rabbitTemplate).convertAndSend(eq(RabbitMQConfig.EXCHANGE), eq(RabbitMQConfig.TRIP_WEATHER_ALERT),
                (Object) contains("\"typeAlerte\":\"QUALITE_AIR_MAUVAIS\""));
    }

    @Test
    void messagesInvalidesOuNormauxSontIgnores() {
        consumer.recevoirPrevision("pas du json");
        consumer.recevoirPrevision("{}");
        consumer.recevoirVigilance("null");
        consumer.recevoirVigilance("{\"zoneId\":\"SFX-01\",\"newLevel\":\"ROUGE\"}");
        consumer.recevoirVigilance("{\"zoneId\":\"TUN\",\"newLevel\":\"VERT\"}");
        consumer.recevoirQualiteAir("{\"zoneId\":\"TUN\",\"ville\":\"Tunis\",\"indice\":\"BON\"}");

        verifyNoInteractions(rabbitTemplate);
    }
}
