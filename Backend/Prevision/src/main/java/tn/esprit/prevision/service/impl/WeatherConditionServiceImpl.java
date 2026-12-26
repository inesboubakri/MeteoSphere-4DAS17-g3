package tn.esprit.prevision.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.config.RedisConfig;
import tn.esprit.prevision.domain.WeatherCondition;
import tn.esprit.prevision.exception.ResourceNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.prevision.repository.*;
import tn.esprit.prevision.service.IWeatherConditionService;

@Service
@RequiredArgsConstructor
public class WeatherConditionServiceImpl implements IWeatherConditionService {

    private final IWeatherConditionRepository conditionRepository;
    private final IForecastRepository forecastRepository;

    @Override
    public WeatherCondition create(WeatherCondition condition) {
        if (condition.getIdCondition() != null) {
            throw new IllegalArgumentException("Une nouvelle condition météo ne doit pas avoir d'identifiant");
        }
        verifierRegles(condition);
        return conditionRepository.save(condition);
    }

    @Override
    public WeatherCondition findById(Long id) {
        return conditionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Condition météo", id));
    }

    @Override
    public List<WeatherCondition> findAll() {
        return conditionRepository.findAll();
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public WeatherCondition update(Long id, WeatherCondition condition) {
        verifierRegles(condition);
        WeatherCondition existant = findById(id);
        existant.setCode(condition.getCode());
        existant.setLibelle(condition.getLibelle());
        existant.setIcone(condition.getIcone());
        return conditionRepository.save(existant);
    }

    /** Supprime aussi les prévisions liées à la condition. */
    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    @Transactional
    public void deleteById(Long id) {
        if (!conditionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Condition météo", id);
        }
        forecastRepository.deleteByWeatherCondition_IdCondition(id);
        conditionRepository.deleteById(id);
    }

    private void verifierRegles(WeatherCondition condition) {
        if (condition.getLibelle() == null || condition.getLibelle().isBlank()) {
            throw new IllegalArgumentException("Le libellé de la condition météo est obligatoire");
        }
    }
}
