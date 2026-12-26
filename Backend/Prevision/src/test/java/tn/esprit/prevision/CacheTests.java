package tn.esprit.prevision;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tn.esprit.prevision.config.RedisConfig;
import tn.esprit.prevision.domain.*;
import tn.esprit.prevision.domain.enums.TypePrevision;
import tn.esprit.prevision.feignClient.OpenMeteoClient;
import tn.esprit.prevision.repository.IForecastRepository;
import tn.esprit.prevision.service.*;
import tn.esprit.prevision.web.dto.OpenMeteoResponse;

/** La liste des prévisions vient du cache, et chaque modification le vide. */
@SpringBootTest
class CacheTests {

    private static final LocalDateTime MIDI = LocalDateTime.of(2030, 1, 1, 12, 0);

    @MockitoBean private RabbitTemplate rabbitTemplate;
    @MockitoBean private OpenMeteoClient openMeteoClient;
    @MockitoSpyBean private IForecastRepository forecastRepository;
    @Autowired private IForecastService forecastService;
    @Autowired private IForecastCorrectionService correctionService;
    @Autowired private IForecastImportService importService;
    @Autowired private ICityService cityService;
    @Autowired private IForecastModelService modelService;
    @Autowired private IWeatherConditionService conditionService;
    @Autowired private CacheManager cacheManager;
    @Autowired private RedisCacheConfiguration redis;

    private City ville;
    private ForecastModel modele;
    private WeatherCondition condition;
    private Forecast prevision;

    @BeforeEach
    void donnees() {
        ville = new City();
        ville.setNom("Sfax");
        ville.setZoneId("SFX-CACHE");
        ville.setLatitude(34.7);
        ville.setLongitude(10.7);
        ville = cityService.create(ville);
        modele = new ForecastModel();
        modele.setNom("Test");
        modele = modelService.create(modele);
        condition = new WeatherCondition();
        condition.setCode("TEST");
        condition.setLibelle("Test");
        condition = conditionService.create(condition);
        prevision = forecastService.create(nouvelle());
    }

    private Forecast nouvelle() {
        Forecast f = new Forecast();
        f.setDateEmission(MIDI.minusHours(6));
        f.setDateCible(MIDI);
        f.setTypePrevision(TypePrevision.HORAIRE);
        f.setTemperature(20.0);
        f.setCity(ville);
        f.setForecastModel(modele);
        f.setWeatherCondition(condition);
        return f;
    }

    private void videLeCache(String action, Runnable modification) {
        forecastService.findAll();
        assertNotNull(cacheManager.getCache(RedisConfig.PREVISIONS).get("toutes"), "la lecture remplit le cache");
        modification.run();
        assertNull(cacheManager.getCache(RedisConfig.PREVISIONS).get("toutes"), action + " doit vider le cache");
    }

    @Test
    void laDeuxiemeLectureNInterrogePasLaBase() {
        clearInvocations(forecastRepository);
        forecastService.findAll();
        forecastService.findAll();
        verify(forecastRepository, times(1)).findAllSaufModeles(any());
    }

    @Test
    void chaqueModificationVideLeCache() {
        videLeCache("créer une prévision", () -> forecastService.create(nouvelle()));
        videLeCache("modifier une prévision", () -> forecastService.update(prevision.getIdForecast(), nouvelle()));
        videLeCache("recevoir une mesure", () -> correctionService.appliquerMesure(
                "SFX-CACHE", 22, MIDI.atZone(ZoneId.systemDefault()).toInstant()));
        ForecastCorrection correction = correctionService.enregistrer(ville.getIdCity(), 1);
        videLeCache("recalculer", () -> correctionService.enregistrer(ville.getIdCity(), 2));
        videLeCache("modifier une correction", () -> correctionService.update(correction.getIdCorrection(), correction));
        videLeCache("supprimer une correction", () -> correctionService.deleteById(correction.getIdCorrection()));
        when(openMeteoClient.previsions(anyDouble(), anyDouble(), anyString())).thenReturn(new OpenMeteoResponse(
                new OpenMeteoResponse.Hourly(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()),
                new OpenMeteoResponse.Daily(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of())));
        videLeCache("importer une ville", () -> importService.importerVille(ville.getIdCity()));
        videLeCache("importer toutes les villes", () -> importService.importerTout());
        videLeCache("modifier une ville", () -> cityService.update(ville.getIdCity(), ville));
        videLeCache("modifier un modèle", () -> modelService.update(modele.getIdModel(), modele));
        videLeCache("modifier une condition", () -> conditionService.update(condition.getIdCondition(), condition));
        videLeCache("supprimer une prévision", () -> forecastService.deleteById(prevision.getIdForecast()));
        videLeCache("supprimer une condition", () -> conditionService.deleteById(condition.getIdCondition()));
        videLeCache("supprimer un modèle", () -> modelService.deleteById(modele.getIdModel()));
        videLeCache("supprimer une ville", () -> cityService.deleteById(ville.getIdCity()));
    }

    @Test
    void leJsonDeRedisGardeToutesLesDonnees() {
        correctionService.enregistrer(ville.getIdCity(), 1.5);
        Forecast avant = forecastService.findById(prevision.getIdForecast());
        var json = redis.getValueSerializationPair();
        Forecast apres = (Forecast) ((List<?>) json.read(json.write(List.of(avant)))).getFirst();
        assertEquals(21.5, apres.getTemperatureCorrigee());
        assertEquals(MIDI, apres.getDatePrevision());
        assertEquals("Sfax", apres.getCity().getNom());
        assertEquals("Test", apres.getForecastModel().getNom());
        assertEquals("TEST", apres.getWeatherCondition().getCode());
    }
}
