package tn.esprit.prevision.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.config.RedisConfig;
import tn.esprit.prevision.domain.ForecastModel;
import tn.esprit.prevision.exception.ResourceNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.prevision.repository.*;
import tn.esprit.prevision.service.IForecastModelService;

@Service
@RequiredArgsConstructor
public class ForecastModelServiceImpl implements IForecastModelService {

    private final IForecastModelRepository modelRepository;
    private final IForecastRepository forecastRepository;
    private final IForecastAccuracyRepository accuracyRepository;

    @Override
    public ForecastModel create(ForecastModel model) {
        if (model.getIdModel() != null) {
            throw new IllegalArgumentException("Un nouveau modèle ne doit pas avoir d'identifiant");
        }
        verifierRegles(model);
        return modelRepository.save(model);
    }

    @Override
    public ForecastModel findById(Long id) {
        return modelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Modèle de prévision", id));
    }

    @Override
    public List<ForecastModel> findAll() {
        return modelRepository.findAll();
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public ForecastModel update(Long id, ForecastModel model) {
        verifierRegles(model);
        ForecastModel existant = findById(id);
        existant.setNom(model.getNom());
        existant.setVersion(model.getVersion());
        existant.setDescription(model.getDescription());
        return modelRepository.save(existant);
    }

    /** Supprime aussi les prévisions et précisions du modèle. */
    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    @Transactional
    public void deleteById(Long id) {
        if (!modelRepository.existsById(id)) {
            throw new ResourceNotFoundException("Modèle de prévision", id);
        }
        forecastRepository.deleteByForecastModel_IdModel(id);
        accuracyRepository.deleteByForecastModel_IdModel(id);
        modelRepository.deleteById(id);
    }

    private void verifierRegles(ForecastModel model) {
        if (model.getNom() == null || model.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du modèle est obligatoire");
        }
    }
}
