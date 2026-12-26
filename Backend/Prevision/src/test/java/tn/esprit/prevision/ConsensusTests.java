package tn.esprit.prevision;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.prevision.consumer.MeasurementConsumer;
import tn.esprit.prevision.domain.City;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.feignClient.OpenMeteoClient;
import tn.esprit.prevision.repository.*;
import tn.esprit.prevision.service.ICityService;
import tn.esprit.prevision.service.IForecastImportService;
import tn.esprit.prevision.service.IForecastService;
import tn.esprit.prevision.web.dto.OpenMeteoModelesResponse;
import tn.esprit.prevision.web.dto.OpenMeteoResponse;

/** Consensus ECMWF / GFS / ICON, avec Open-Meteo simulé. */
@SpringBootTest
class ConsensusTests {

    private static final LocalDateTime HEURE = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);

    @MockitoBean private OpenMeteoClient openMeteoClient;
    @MockitoBean private RabbitTemplate rabbitTemplate;
    @Autowired private WebApplicationContext context;
    @Autowired private MeasurementConsumer consumer;
    @Autowired private ICityService cityService;
    @Autowired private IForecastService forecastService;
    @Autowired private IForecastImportService importService;
    @Autowired private IForecastRepository forecastRepository;
    @Autowired private IForecastAccuracyRepository accuracyRepository;
    @Autowired private IForecastCorrectionRepository correctionRepository;
    @Autowired private ICityRepository cityRepository;
    private MockMvc mockMvc;
    private City sfax;

    @BeforeEach
    void donnees() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        forecastRepository.deleteAll();
        accuracyRepository.deleteAll();
        correctionRepository.deleteAll();
        cityRepository.deleteAll();
        sfax = new City();
        sfax.setNom("Sfax");
        sfax.setZoneId("SFX");
        sfax.setLatitude(34.74);
        sfax.setLongitude(10.76);
        sfax = cityService.create(sfax);
        when(openMeteoClient.previsions(anyDouble(), anyDouble(), anyString())).thenReturn(new OpenMeteoResponse(
                new OpenMeteoResponse.Hourly(List.of(HEURE), List.of(15.0), List.of(60.0), List.of(10.0),
                        List.of(1015.0), List.of(0.0), List.of(0), List.of(24140.0)),
                new OpenMeteoResponse.Daily(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of())));
    }

    private void modeles(Double ecmwf, Double gfs, Double icon) {
        Map<String, List<Object>> heures = new java.util.HashMap<>(Map.of("time", List.of(HEURE.toString()),
                "temperature_2m_ecmwf_ifs025", List.of(ecmwf), "temperature_2m_gfs_seamless", List.of(gfs)));
        heures.put("temperature_2m_icon_seamless", java.util.Collections.singletonList(icon));
        when(openMeteoClient.previsionsParModele(anyDouble(), anyDouble(), anyString()))
                .thenReturn(new OpenMeteoModelesResponse(heures, Map.of("time", List.of())));
    }

    @Test
    void laMoyenneDesTroisModelesEstLaSeulePrevisionEnvoyee() throws Exception {
        modeles(11.7, 12.8, 10.6);
        assertEquals(1, importService.importerVille(sfax.getIdCity()));
        importService.importerVille(sfax.getIdCity());

        assertEquals(4, forecastRepository.count(), "une finale et trois avis, sans doublon au deuxième import");
        List<Forecast> envoyees = forecastService.findAll();
        assertEquals(1, envoyees.size(), "Air et Voyages ne doivent pas recevoir les avis");
        assertEquals(11.7, envoyees.getFirst().getTemperature());
        assertEquals(24.1, envoyees.getFirst().getVisibilite());

        mockMvc.perform(get("/forecasts/" + envoyees.getFirst().getIdForecast() + "/consensus")).andExpect(status().isOk())
                .andExpect(jsonPath("$.valeur").value(11.7)).andExpect(jsonPath("$.ecart").value(2.2))
                .andExpect(jsonPath("$.fiable").value(true))
                .andExpect(jsonPath("$.modeles[0].modele").value("ECMWF"))
                .andExpect(jsonPath("$.modeles[0].poids").value(33.3));
        mockMvc.perform(get("/forecasts/999999/consensus")).andExpect(status().isNotFound());
    }

    @Test
    void uneMesureReelleDonnePlusDePoidsAuModeleLePlusPrecis() throws Exception {
        modeles(10.0, 14.0, 18.0);
        importService.importerVille(sfax.getIdCity());
        Long id = forecastService.findAll().getFirst().getIdForecast();
        assertEquals(14.0, forecastService.findById(id).getTemperature());
        mockMvc.perform(get("/forecasts/" + id + "/consensus")).andExpect(jsonPath("$.fiable").value(false));

        // 18 °C mesurés : ICON a raison, GFS se trompe de 4 °C et ECMWF de 8 °C -> poids 1/0,5, 1/4 et 1/8
        consumer.recevoirMesure("""
                {"source":"iot","zoneId":"SFX-01","type":"temperature","value":18,"timestamp":"%s"}
                """.formatted(HEURE.atZone(ZoneId.systemDefault()).toInstant()));

        assertEquals(3, accuracyRepository.count());
        assertEquals(17.2, forecastService.findById(id).getTemperature());
        assertEquals(18.0, forecastService.findById(id).getTemperatureCorrigee());
        mockMvc.perform(get("/forecasts/" + id + "/consensus"))
                .andExpect(jsonPath("$.modeles[2].poids").value(84.2))
                .andExpect(jsonPath("$.modeles[2].erreurMoyenne").value(0.0));
    }

    @Test
    void unModeleAbsentOuEnPanneNEmpechePasLaPrevision() {
        modeles(12.0, 14.0, null);
        importService.importerVille(sfax.getIdCity());
        assertEquals(13.0, forecastService.findAll().getFirst().getTemperature());

        forecastRepository.deleteAll();
        when(openMeteoClient.previsionsParModele(anyDouble(), anyDouble(), anyString()))
                .thenReturn(new OpenMeteoModelesResponse(Map.of(), Map.of()));
        importService.importerVille(sfax.getIdCity());
        assertEquals(15.0, forecastService.findAll().getFirst().getTemperature(), "valeur d'Open-Meteo");
    }
}
