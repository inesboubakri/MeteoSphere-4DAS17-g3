package tn.esprit.prevision.service.impl;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.config.RedisConfig;
import tn.esprit.prevision.domain.City;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.domain.ForecastCorrection;
import tn.esprit.prevision.domain.ForecastModel;
import tn.esprit.prevision.domain.WeatherCondition;
import tn.esprit.prevision.domain.enums.TypePrevision;
import tn.esprit.prevision.exception.ConflictException;
import tn.esprit.prevision.feignClient.OpenMeteoClient;
import tn.esprit.prevision.producer.ForecastProducer;
import tn.esprit.prevision.repository.*;
import tn.esprit.prevision.service.ICityService;
import tn.esprit.prevision.service.IConsensusService;
import tn.esprit.prevision.service.IForecastImportService;
import tn.esprit.prevision.web.dto.OpenMeteoModelesResponse;
import tn.esprit.prevision.web.dto.OpenMeteoResponse;

@Slf4j
@Service
@RequiredArgsConstructor
public class ForecastImportServiceImpl implements IForecastImportService {

    /** Modèle des prévisions finales, celles que lisent les écrans et les autres services. */
    static final String MODELE = "Open-Meteo";
    /** Nom chez Open-Meteo de chaque modèle du consensus. */
    private static final Map<String, String> CODES = Map.of(
            "ECMWF", "ecmwf_ifs025", "GFS", "gfs_seamless", "ICON", "icon_seamless");

    private final OpenMeteoClient openMeteoClient;
    private final ICityService cityService;
    private final IForecastRepository forecastRepository;
    private final IForecastModelRepository modelRepository;
    private final IWeatherConditionRepository conditionRepository;
    private final IForecastCorrectionRepository correctionRepository;
    private final ForecastProducer forecastProducer;
    private final IConsensusService consensusService;

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public int importerTout() {
        int total = 0;
        RuntimeException panne = null;
        for (City city : cityService.findAll()) {
            try {
                total += importerVille(city.getIdCity());
            } catch (FeignException | CallNotPermittedException e) {
                panne = e;
                log.error("Import Open-Meteo impossible pour {} : {}", city.getNom(), e.getMessage());
            } catch (RuntimeException e) {
                log.error("Import ignoré pour {} : {}", city.getNom(), e.getMessage());
            }
        }
        if (total == 0 && panne != null) {
            throw panne; // Open-Meteo est injoignable : l'appelant reçoit 503
        }
        if (total > 0) {
            forecastProducer.demanderMesures();
        }
        return total;
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public int importerVille(Long cityId) {
        City city = cityService.findById(cityId);
        if (city.getLatitude() == null || city.getLongitude() == null) {
            throw new ConflictException("La ville " + city.getNom() + " n'a pas de coordonnées");
        }
        String fuseau = ZoneId.systemDefault().getId();
        OpenMeteoResponse meteo = openMeteoClient.previsions(city.getLatitude(), city.getLongitude(), fuseau);
        importerModeles(city, openMeteoClient.previsionsParModele(city.getLatitude(), city.getLongitude(), fuseau));

        Import lot = new Import(city, MODELE, "Prévisions réelles importées toutes les heures : consensus de "
                + String.join(", ", ConsensusServiceImpl.MODELES));
        OpenMeteoResponse.Hourly h = meteo.hourly();
        for (int i = 0; i < h.time().size(); i++) {
            lot.ajouter(TypePrevision.HORAIRE, h.time().get(i), h.temperature().get(i), h.humidite().get(i),
                    h.vent().get(i), h.pression().get(i), h.precipitation().get(i), h.code().get(i));
            if (h.visibility() != null && h.visibility().get(i) != null && h.temperature().get(i) != null) {
                lot.previsions.getLast().setVisibilite(ForecastCorrectionServiceImpl.arrondir(h.visibility().get(i) / 1000));
            }
        }
        OpenMeteoResponse.Daily d = meteo.daily();
        for (int i = 0; i < d.time().size(); i++) {
            lot.ajouter(TypePrevision.JOURNALIERE, d.time().get(i).atTime(12, 0), d.temperature().get(i), d.humidite().get(i),
                    d.vent().get(i), d.pression().get(i), d.precipitation().get(i), d.code().get(i));
        }
        if (lot.previsions.isEmpty()) {
            return 0;
        }
        consensusService.appliquer(cityId, lot.previsions);
        List<Forecast> saved = forecastRepository.saveAll(lot.previsions);

        // Un seul message par ville (l'heure en cours) : les consommateurs relisent le reste avec GET /api/forecasts
        Forecast actuelle = saved.getFirst();
        double ecart = correctionRepository.findByCityId(cityId).map(ForecastCorrection::getEcartTemperature).orElse(0.0);
        actuelle.setTemperatureCorrigee(ForecastCorrectionServiceImpl.arrondir(actuelle.getTemperature() + ecart));
        forecastProducer.publier(actuelle, "IMPORT");
        log.info("Open-Meteo : {} prévisions importées pour {}", saved.size(), city.getNom());
        return saved.size();
    }

    /** Enregistre l'avis de chaque modèle : il sert au consensus, puis à mesurer la précision du modèle. */
    private void importerModeles(City city, OpenMeteoModelesResponse reponse) {
        if (reponse == null) {
            return;
        }
        CODES.forEach((nom, code) -> {
            Import lot = new Import(city, nom, "Modèle du consensus");
            reponse.horaires(code).forEach((date, t) ->
                    lot.ajouter(TypePrevision.HORAIRE, date, t, null, null, null, null, null));
            reponse.journalieres(code).forEach((date, t) ->
                    lot.ajouter(TypePrevision.JOURNALIERE, date, t, null, null, null, null, null));
            forecastRepository.saveAll(lot.previsions);
        });
    }

    /** Prévisions d'une ville pour un modèle : met à jour celles qui existent déjà au lieu de créer des doublons. */
    private class Import {
        private final City city;
        private final ForecastModel modele;
        private final LocalDateTime emission = LocalDateTime.now().withSecond(0).withNano(0);
        private final Map<String, WeatherCondition> conditions = new HashMap<>();
        private final Map<String, Forecast> existantes = new HashMap<>();
        private final List<Forecast> previsions = new ArrayList<>();

        Import(City city, String nom, String description) {
            this.city = city;
            this.modele = modelRepository.findFirstByNomOrderByIdModel(nom)
                    .orElseGet(() -> modelRepository.save(nouveauModele(nom, description)));
            forecastRepository.findByCity_IdCityAndForecastModel_IdModelAndDateCibleGreaterThanEqual(
                            city.getIdCity(), modele.getIdModel(), emission.toLocalDate().atStartOfDay())
                    .forEach(f -> existantes.put(cle(f.getTypePrevision(), f.getDateCible()), f));
        }

        void ajouter(TypePrevision type, LocalDateTime cible, Double temperature, Double humidite, Double vent,
                     Double pression, Double precipitation, Integer code) {
            if (temperature == null) {
                return; // trou dans les données d'Open-Meteo
            }
            Forecast f = existantes.getOrDefault(cle(type, cible), new Forecast());
            f.setTypePrevision(type);
            f.setDateCible(cible);
            // l'heure en cours a déjà commencé : l'émission ne doit pas dépasser la date cible
            f.setDateEmission(emission.isAfter(cible) ? cible : emission);
            f.setTemperature(temperature);
            f.setHumidite(humidite);
            f.setVitesseVent(vent);
            f.setPression(pression);
            f.setPrecipitation(precipitation);
            f.setCity(city);
            f.setForecastModel(modele);
            f.setWeatherCondition(condition(code));
            previsions.add(f);
        }

        private String cle(TypePrevision type, LocalDateTime cible) {
            return type + "@" + cible;
        }

        private WeatherCondition condition(Integer wmo) {
            if (wmo == null) {
                return null;
            }
            WeatherCondition modeleCondition = depuisCodeWmo(wmo);
            return conditions.computeIfAbsent(modeleCondition.getCode(),
                    code -> conditionRepository.findFirstByCodeOrderByIdCondition(code)
                            .orElseGet(() -> conditionRepository.save(modeleCondition)));
        }
    }

    private static ForecastModel nouveauModele(String nom, String description) {
        ForecastModel m = new ForecastModel();
        m.setNom(nom);
        m.setVersion("v1");
        m.setDescription(description);
        return m;
    }

    /** Codes météo WMO utilisés par Open-Meteo, regroupés en six conditions. */
    static WeatherCondition depuisCodeWmo(int wmo) {
        String[] c;
        if (wmo <= 1) c = new String[]{"SUN", "Ensoleillé", "☀️"};
        else if (wmo <= 3) c = new String[]{"CLOUD", "Nuageux", "⛅"};
        else if (wmo == 45 || wmo == 48) c = new String[]{"FOG", "Brouillard", "🌫️"};
        else if ((wmo >= 71 && wmo <= 77) || wmo == 85 || wmo == 86) c = new String[]{"SNOW", "Neige", "❄️"};
        else if (wmo >= 95) c = new String[]{"STORM", "Orage", "⛈️"};
        else c = new String[]{"RAIN", "Pluvieux", "🌧️"};
        WeatherCondition condition = new WeatherCondition();
        condition.setCode(c[0]);
        condition.setLibelle(c[1]);
        condition.setIcone(c[2]);
        return condition;
    }
}
