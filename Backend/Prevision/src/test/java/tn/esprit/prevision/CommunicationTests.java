package tn.esprit.prevision;

import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import feign.FeignException;
import feign.Request;
import feign.codec.DecodeException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.prevision.consumer.MeasurementConsumer;
import tn.esprit.prevision.domain.*;
import tn.esprit.prevision.domain.enums.TypePrevision;
import tn.esprit.prevision.feignClient.IngestionClient;
import tn.esprit.prevision.feignClient.OpenMeteoClient;
import tn.esprit.prevision.repository.*;
import tn.esprit.prevision.service.*;
import tn.esprit.prevision.web.dto.OpenMeteoResponse;
import tn.esprit.prevision.web.dto.RawObservation;

/** Communications avec les autres microservices : Ingestion (OpenFeign) et RabbitMQ sont simulés. */
@SpringBootTest
class CommunicationTests {

    private static final LocalDateTime MIDI = LocalDateTime.of(2030, 1, 1, 12, 0);

    @MockitoBean private IngestionClient ingestionClient;
    @MockitoBean private OpenMeteoClient openMeteoClient;
    @MockitoBean private RabbitTemplate rabbitTemplate;

    @Autowired private WebApplicationContext context;
    @Autowired private MeasurementConsumer consumer;
    @Autowired private ICityService cityService;
    @Autowired private IForecastModelService modelService;
    @Autowired private IForecastService forecastService;
    @Autowired private IForecastRepository forecastRepository;
    @Autowired private IForecastAccuracyRepository accuracyRepository;
    @Autowired private IForecastCorrectionRepository correctionRepository;
    @Autowired private ICityRepository cityRepository;

    private MockMvc mockMvc;
    private City tunis;
    private ForecastModel modele;
    private Forecast prevision;

    @BeforeEach
    void donnees() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        forecastRepository.deleteAll();
        accuracyRepository.deleteAll();
        correctionRepository.deleteAll();
        cityRepository.deleteAll();

        tunis = new City();
        tunis.setNom("Tunis");
        tunis.setZoneId("TUN");
        tunis = cityService.create(tunis);
        modele = new ForecastModel();
        modele.setNom("Open-Meteo");
        modele = modelService.create(modele);
        prevision = new Forecast();
        prevision.setDateEmission(MIDI.minusHours(6));
        prevision.setDateCible(MIDI);
        prevision.setTypePrevision(TypePrevision.HORAIRE);
        prevision.setTemperature(20.0);
        prevision.setCity(tunis);
        prevision.setForecastModel(modele);
        prevision = forecastService.create(prevision);
    }

    private static Instant instant(LocalDateTime date) {
        return date.atZone(ZoneId.systemDefault()).toInstant();
    }

    private String mesure(String zone, String type, double valeur, LocalDateTime date) {
        return """
                {"source":"iot","sourceId":"station-12","zoneId":"%s","type":"%s","value":%s,"unit":"C","timestamp":"%s"}
                """.formatted(zone, type, valeur, instant(date));
    }

    private RawObservation observation(Double temperature, LocalDateTime date) {
        return new RawObservation("TUN", temperature, instant(date));
    }

    private String recalcul() {
        return "/forecast-accuracies/recalculate?cityId=" + tunis.getIdCity() + "&modelId=" + modele.getIdModel();
    }

    // ------------------------------------------------------------- RabbitMQ

    @Test
    void uneCreationPublieForecastUpdated() {
        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate).convertAndSend(eq("meteosphere.events"), eq("forecast.updated"), (Object) message.capture());
        assertTrue(message.getValue().contains("\"cause\":\"CREATION\""), message.getValue());
        assertTrue(message.getValue().contains("\"zoneId\":\"TUN\""), message.getValue());
        assertTrue(message.getValue().contains("\"dateCible\":\"2030-01-01T12:00:00\""), message.getValue());
    }

    @Test
    void uneMesureCorrigeLaPrevisionPuisPublie() {
        clearInvocations(rabbitTemplate);
        consumer.recevoirMesure(mesure("TUN", "temperature", 23, MIDI.plusMinutes(20)));

        assertEquals(23.0, forecastService.findById(prevision.getIdForecast()).getTemperatureCorrigee());
        assertEquals(20.0, forecastService.findById(prevision.getIdForecast()).getTemperature(), "la valeur du modèle reste intacte");
        verify(rabbitTemplate).convertAndSend(eq("meteosphere.events"), eq("forecast.updated"),
                (Object) contains("\"temperature\":23.0"));

        // deuxième mesure : moyenne entre l'ancien écart (3) et le nouveau (1)
        consumer.recevoirMesure(mesure("TUN", "TEMPERATURE", 21, MIDI));
        assertEquals(2.0, correctionRepository.findByCityId(tunis.getIdCity()).orElseThrow().getEcartTemperature());
    }

    @Test
    void lesMesuresInutilisablesSontIgnorees() {
        clearInvocations(rabbitTemplate);
        consumer.recevoirMesure("pas du json");
        consumer.recevoirMesure("null");
        consumer.recevoirMesure("{}");
        consumer.recevoirMesure(mesure("TUN", "humidite", 80, MIDI));
        consumer.recevoirMesure(mesure("SFX", "temperature", 30, MIDI));
        consumer.recevoirMesure(mesure("TUN", "temperature", 30, MIDI.plusHours(5)));
        assertEquals(0, correctionRepository.count());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void unePanneRabbitNeBloquePasLaModification() {
        doThrow(new AmqpConnectException(new RuntimeException("arrêté")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        prevision.setTemperature(25.0);
        assertEquals(25.0, forecastService.update(prevision.getIdForecast(), prevision).getTemperature());
    }

    // ------------------------------------------------------------- OpenFeign

    @Test
    void leRecalculCompareAvecIngestion() throws Exception {
        when(ingestionClient.findByZone("TUN")).thenReturn(List.of(
                observation(21.0, MIDI), observation(25.0, MIDI.plusMinutes(30)),
                observation(null, MIDI), observation(40.0, MIDI.plusDays(1))));

        mockMvc.perform(post(recalcul())).andExpect(status().isOk())
                .andExpect(jsonPath("$.erreurMoyenne").value(3.0))
                .andExpect(jsonPath("$.tauxPrecision").value(50.0));
        mockMvc.perform(post(recalcul())).andExpect(status().isOk());

        assertEquals(1, accuracyRepository.count(), "un nouveau calcul remplace l'ancien");
        assertEquals(3.0, correctionRepository.findByCityId(tunis.getIdCity()).orElseThrow().getEcartTemperature());
    }

    /** Copie d'une vraie réponse d'Ingestion : si un nom de champ change, ce test échoue. */
    @Test
    void uneObservationDIngestionEstBienLue() {
        RawObservation lue = new JsonMapper().readValue("""
                {"idObservation":"6770","idJob":"6771","zoneId":"TUN","payload":"{}","temperature":12.4,
                 "dateReception":"2026-12-27T20:00:00Z"}""", RawObservation.class);
        assertEquals(new RawObservation("TUN", 12.4, Instant.parse("2026-12-27T20:00:00Z")), lue);
    }

    @Test
    void leRecalculTraduitLesErreurs() throws Exception {
        when(ingestionClient.findByZone("TUN")).thenReturn(List.of());
        mockMvc.perform(post(recalcul())).andExpect(status().isConflict());
        mockMvc.perform(post("/forecast-accuracies/recalculate?cityId=999999&modelId=1")).andExpect(status().isNotFound());

        Request requete = Request.create(Request.HttpMethod.GET, "http://INGESTION", Map.of(), null, StandardCharsets.UTF_8, null);
        when(ingestionClient.findByZone("TUN")).thenThrow(new FeignException.ServiceUnavailable("arrêté", requete, null, null));
        mockMvc.perform(post(recalcul())).andExpect(status().isServiceUnavailable());
        reset(ingestionClient);
        when(ingestionClient.findByZone("TUN")).thenThrow(new DecodeException(200, "illisible", requete));
        mockMvc.perform(post(recalcul())).andExpect(status().isBadGateway());
        reset(ingestionClient);
        when(ingestionClient.findByZone("TUN")).thenThrow(new FeignException.NotFound("absent", requete, null, null));
        mockMvc.perform(post(recalcul())).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------- Open-Meteo

    private static OpenMeteoResponse meteo(double temperature) {
        LocalDateTime heure = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
        return new OpenMeteoResponse(
                new OpenMeteoResponse.Hourly(List.of(heure, heure.plusHours(1), heure.plusHours(2)),
                        Arrays.asList(temperature, 18.0, null), List.of(60.0, 61.0, 62.0), List.of(10.0, 11.0, 12.0),
                        List.of(1015.0, 1015.0, 1015.0), List.of(0.0, 1.5, 0.0), List.of(0, 61, 0),
                        List.of(24140.0, 8000.0, 500.0)),
                new OpenMeteoResponse.Daily(List.of(heure.toLocalDate().plusDays(1)), List.of(19.0), List.of(65.0),
                        List.of(20.0), List.of(1016.0), List.of(0.0), List.of(95)));
    }

    @Test
    void lImportNeCreePasDeDoublonsEtPublieUneFoisParVille() throws Exception {
        tunis.setLatitude(36.8);
        tunis.setLongitude(10.18);
        cityService.update(tunis.getIdCity(), tunis);
        clearInvocations(rabbitTemplate);

        when(openMeteoClient.previsions(eq(36.8), eq(10.18), anyString())).thenReturn(meteo(17));
        mockMvc.perform(post("/forecasts/import")).andExpect(status().isOk()).andExpect(jsonPath("$.previsions").value(3));
        when(openMeteoClient.previsions(eq(36.8), eq(10.18), anyString())).thenReturn(meteo(21));
        mockMvc.perform(post("/forecasts/import?cityId=" + tunis.getIdCity())).andExpect(status().isOk());

        List<Forecast> importees = forecastService.findAll().stream()
                .filter(f -> !f.getIdForecast().equals(prevision.getIdForecast())).toList();
        assertEquals(List.of(21.0, 18.0, 19.0), importees.stream().map(Forecast::getTemperature).toList());
        assertEquals(List.of("SUN", "RAIN", "STORM"),
                importees.stream().map(f -> f.getWeatherCondition().getCode()).toList());
        verify(rabbitTemplate, times(2)).convertAndSend(eq("meteosphere.events"), eq("forecast.updated"),
                (Object) contains("\"cause\":\"IMPORT\""));
    }

    @Test
    void openMeteoInjoignableDonne503() throws Exception {
        tunis.setLatitude(36.8);
        tunis.setLongitude(10.18);
        cityService.update(tunis.getIdCity(), tunis);
        Request requete = Request.create(Request.HttpMethod.GET, "https://api.open-meteo.com", Map.of(), null, StandardCharsets.UTF_8, null);
        when(openMeteoClient.previsions(anyDouble(), anyDouble(), anyString()))
                .thenThrow(new FeignException.ServiceUnavailable("arrêté", requete, null, null));
        mockMvc.perform(post("/forecasts/import")).andExpect(status().isServiceUnavailable());
        assertEquals(1, forecastRepository.count(), "les prévisions existantes sont conservées");
    }

    // ------------------------------------------------------------- Contrats REST

    @Test
    void leJsonGardeLeChampLuParAirEtSante() throws Exception {
        mockMvc.perform(get("/forecasts")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].datePrevision").value("2030-01-01T12:00:00"))
                .andExpect(jsonPath("$[0].dateCible").value("2030-01-01T12:00:00"))
                .andExpect(jsonPath("$[0].city.nom").value("Tunis"));
    }

    @Test
    void uneVilleInconnueDonne404EtLaSuppressionNettoieTout() throws Exception {
        mockMvc.perform(post("/forecasts").contentType("application/json").content("""
                {"dateCible":"2030-01-01T12:00","typePrevision":"HORAIRE","temperature":20,"city":{"idCity":999999}}"""))
                .andExpect(status().isNotFound());

        consumer.recevoirMesure(mesure("TUN", "temperature", 23, MIDI));
        mockMvc.perform(delete("/cities/" + tunis.getIdCity())).andExpect(status().isNoContent());
        assertEquals(0, forecastRepository.count());
        assertEquals(0, correctionRepository.count());
    }

    @Test
    void lAjustementManuelEstBorne() throws Exception {
        consumer.recevoirMesure(mesure("TUN", "temperature", 50, MIDI));
        ForecastCorrection correction = correctionRepository.findByCityId(tunis.getIdCity()).orElseThrow();
        assertEquals(10.0, correction.getEcartTemperature());

        String url = "/forecast-corrections/" + correction.getIdCorrection();
        mockMvc.perform(put(url).contentType("application/json").content("{\"ecartTemperature\":-0.6}")).andExpect(status().isOk());
        mockMvc.perform(put(url).contentType("application/json").content("{\"ecartTemperature\":11}")).andExpect(status().isBadRequest());
        assertEquals(19.4, forecastService.findById(prevision.getIdForecast()).getTemperatureCorrigee());
    }
}
