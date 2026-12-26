package tn.esprit.prevision.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.config.RedisConfig;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.domain.ForecastCorrection;
import tn.esprit.prevision.exception.ResourceNotFoundException;
import tn.esprit.prevision.producer.ForecastProducer;
import tn.esprit.prevision.repository.IForecastCorrectionRepository;
import tn.esprit.prevision.repository.IForecastRepository;
import tn.esprit.prevision.service.ICityService;
import tn.esprit.prevision.service.IForecastModelService;
import tn.esprit.prevision.service.IForecastService;
import tn.esprit.prevision.service.IWeatherConditionService;

@Service
@RequiredArgsConstructor
public class ForecastServiceImpl implements IForecastService {

    private final IForecastRepository forecastRepository;
    private final IForecastCorrectionRepository correctionRepository;
    private final ICityService cityService;
    private final IWeatherConditionService conditionService;
    private final IForecastModelService modelService;
    private final ForecastProducer forecastProducer;

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public Forecast create(Forecast forecast) {
        if (forecast.getIdForecast() != null) {
            throw new IllegalArgumentException("Une nouvelle prévision ne doit pas avoir d'identifiant");
        }
        if (forecast.getDateEmission() == null) {
            forecast.setDateEmission(LocalDateTime.now());
        }
        verifierRegles(forecast);
        chargerAssociations(forecast);
        return publier(forecastRepository.save(forecast), "CREATION");
    }

    @Override
    public Forecast findById(Long id) {
        return corriger(List.of(trouver(id))).getFirst();
    }

    @Override
    @Cacheable(cacheNames = RedisConfig.PREVISIONS, key = "'toutes'")
    public List<Forecast> findAll() {
        // une seule prévision par date : l'avis de chaque modèle se lit dans GET /forecasts/{id}/consensus
        return corriger(forecastRepository.findAllSaufModeles(ConsensusServiceImpl.MODELES));
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public Forecast update(Long id, Forecast forecast) {
        Forecast existant = trouver(id);
        if (forecast.getDateEmission() == null) {
            forecast.setDateEmission(existant.getDateEmission());
        }
        verifierRegles(forecast);
        chargerAssociations(forecast);
        existant.setDateEmission(forecast.getDateEmission());
        existant.setDateCible(forecast.getDateCible());
        existant.setTypePrevision(forecast.getTypePrevision());
        existant.setTemperature(forecast.getTemperature());
        existant.setHumidite(forecast.getHumidite());
        existant.setVitesseVent(forecast.getVitesseVent());
        existant.setPression(forecast.getPression());
        existant.setPrecipitation(forecast.getPrecipitation());
        existant.setCity(forecast.getCity());
        existant.setWeatherCondition(forecast.getWeatherCondition());
        existant.setForecastModel(forecast.getForecastModel());
        return publier(forecastRepository.save(existant), "MODIFICATION");
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public void deleteById(Long id) {
        if (!forecastRepository.existsById(id)) {
            throw new ResourceNotFoundException("Prévision", id);
        }
        forecastRepository.deleteById(id);
    }

    private Forecast trouver(Long id) {
        return forecastRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prévision", id));
    }

    private Forecast publier(Forecast forecast, String cause) {
        corriger(List.of(forecast));
        forecastProducer.publier(forecast, cause);
        return forecast;
    }

    /** Remplit temperatureCorrigee avec l'écart de chaque ville. */
    private List<Forecast> corriger(List<Forecast> forecasts) {
        Map<Long, Double> ecarts = correctionRepository.findAll().stream()
                .collect(Collectors.toMap(ForecastCorrection::getCityId, ForecastCorrection::getEcartTemperature));
        forecasts.forEach(f -> {
            double ecart = f.getCity() == null ? 0 : ecarts.getOrDefault(f.getCity().getIdCity(), 0.0);
            f.setTemperatureCorrigee(ForecastCorrectionServiceImpl.arrondir(f.getTemperature() + ecart));
        });
        return forecasts;
    }

    /** Remplace {"idCity": 1} par la ville complète ; 404 si elle n'existe pas (idem condition et modèle). */
    private void chargerAssociations(Forecast f) {
        if (f.getCity() != null) {
            f.setCity(cityService.findById(idObligatoire(f.getCity().getIdCity(), "city.idCity")));
        }
        if (f.getWeatherCondition() != null) {
            f.setWeatherCondition(conditionService.findById(
                    idObligatoire(f.getWeatherCondition().getIdCondition(), "weatherCondition.idCondition")));
        }
        if (f.getForecastModel() != null) {
            f.setForecastModel(modelService.findById(
                    idObligatoire(f.getForecastModel().getIdModel(), "forecastModel.idModel")));
        }
    }

    private Long idObligatoire(Long id, String champ) {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant " + champ + " est obligatoire");
        }
        return id;
    }

    private void verifierRegles(Forecast forecast) {
        if (forecast.getTemperature() == null) {
            throw new IllegalArgumentException("La température est obligatoire");
        }
        if (forecast.getDateCible() == null || forecast.getTypePrevision() == null) {
            throw new IllegalArgumentException("La date cible et le type de prévision sont obligatoires");
        }
        if (forecast.getDateCible().isBefore(forecast.getDateEmission())) {
            throw new IllegalArgumentException("La date cible ne peut pas précéder la date d'émission");
        }
    }
}
