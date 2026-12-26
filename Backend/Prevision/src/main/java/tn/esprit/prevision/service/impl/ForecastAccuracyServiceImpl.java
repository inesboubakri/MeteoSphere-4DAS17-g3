package tn.esprit.prevision.service.impl;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.domain.City;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.domain.ForecastAccuracy;
import tn.esprit.prevision.domain.ForecastModel;
import tn.esprit.prevision.domain.enums.TypePrevision;
import tn.esprit.prevision.exception.ConflictException;
import tn.esprit.prevision.exception.ResourceNotFoundException;
import tn.esprit.prevision.feignClient.IngestionClient;
import tn.esprit.prevision.repository.IForecastAccuracyRepository;
import tn.esprit.prevision.repository.IForecastRepository;
import tn.esprit.prevision.service.ICityService;
import tn.esprit.prevision.service.IConsensusService;
import tn.esprit.prevision.service.IForecastAccuracyService;
import tn.esprit.prevision.service.IForecastCorrectionService;
import tn.esprit.prevision.service.IForecastModelService;
import tn.esprit.prevision.web.dto.RawObservation;

@Service
@RequiredArgsConstructor
public class ForecastAccuracyServiceImpl implements IForecastAccuracyService {

    /** Une prévision est jugée précise à 2 °C près. */
    static final double SEUIL_PRECISION = 2;

    private final IForecastAccuracyRepository accuracyRepository;
    private final IForecastRepository forecastRepository;
    private final ICityService cityService;
    private final IForecastModelService modelService;
    private final IForecastCorrectionService correctionService;
    private final IngestionClient ingestionClient;
    private final IConsensusService consensusService;

    @Override
    public ForecastAccuracy create(ForecastAccuracy accuracy) {
        if (accuracy.getIdAccuracy() != null) {
            throw new IllegalArgumentException("Une nouvelle mesure de précision ne doit pas avoir d'identifiant");
        }
        verifierRegles(accuracy);
        return enregistrer(accuracy);
    }

    /** Le poids du modèle change : les prévisions à venir de la ville aussi. */
    private ForecastAccuracy enregistrer(ForecastAccuracy accuracy) {
        ForecastAccuracy saved = accuracyRepository.save(accuracy);
        if (saved.getCityId() != null) {
            consensusService.recalculer(saved.getCityId());
        }
        return saved;
    }

    @Override
    public ForecastAccuracy findById(Long id) {
        return accuracyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Précision de prévision", id));
    }

    @Override
    public List<ForecastAccuracy> findAll() {
        return accuracyRepository.findAll();
    }

    @Override
    public ForecastAccuracy update(Long id, ForecastAccuracy accuracy) {
        verifierRegles(accuracy);
        ForecastAccuracy existant = findById(id);
        existant.setDateEvaluation(accuracy.getDateEvaluation());
        existant.setCityId(accuracy.getCityId());
        existant.setErreurMoyenne(accuracy.getErreurMoyenne());
        existant.setTauxPrecision(accuracy.getTauxPrecision());
        existant.setForecastModel(accuracy.getForecastModel());
        return enregistrer(existant);
    }

    @Override
    public void deleteById(Long id) {
        ForecastAccuracy accuracy = findById(id);
        accuracyRepository.deleteById(id);
        if (accuracy.getCityId() != null) {
            consensusService.recalculer(accuracy.getCityId());
        }
    }

    @Override
    public ForecastAccuracy recalculate(Long cityId, Long modelId) {
        City city = cityService.findById(cityId);
        ForecastModel model = modelService.findById(modelId);
        if (city.getZoneId() == null || city.getZoneId().isBlank()) {
            throw new ConflictException("La ville " + city.getNom() + " n'a pas de zone");
        }
        List<Forecast> previsions = forecastRepository
                .findByCity_IdCityAndForecastModel_IdModelAndTypePrevision(cityId, modelId, TypePrevision.HORAIRE);

        // ponytail: Ingestion n'a pas de filtre, on lit tout ; passer à ?zoneId=&depuis= quand il existera
        List<Double> ecarts = ingestionClient.findAll().stream()
                .filter(o -> city.couvre(o.zoneId()) && o.temperature() != null && o.dateObservation() != null)
                .map(o -> ecart(o, previsions))
                .flatMap(Optional::stream)
                .toList();
        if (ecarts.isEmpty()) {
            throw new ConflictException("Aucune observation comparable aux prévisions de " + city.getNom());
        }

        double erreur = ecarts.stream().mapToDouble(Math::abs).average().orElseThrow();
        double precises = ecarts.stream().filter(e -> Math.abs(e) <= SEUIL_PRECISION).count();
        ForecastAccuracy accuracy = accuracyRepository
                .findFirstByCityIdAndForecastModel_IdModelOrderByIdAccuracyDesc(cityId, modelId)
                .orElseGet(ForecastAccuracy::new);
        accuracy.setCityId(cityId);
        accuracy.setForecastModel(model);
        accuracy.setDateEvaluation(LocalDate.now());
        accuracy.setErreurMoyenne(ForecastCorrectionServiceImpl.arrondir(erreur));
        accuracy.setTauxPrecision(ForecastCorrectionServiceImpl.arrondir(100 * precises / ecarts.size()));
        ForecastAccuracy saved = enregistrer(accuracy);
        correctionService.enregistrer(cityId, ecarts.stream().mapToDouble(e -> e).average().orElseThrow());
        return saved;
    }

    /** Mesuré moins prévu, pour la prévision la plus proche de l'observation. */
    private Optional<Double> ecart(RawObservation observation, List<Forecast> previsions) {
        LocalDateTime moment = LocalDateTime.ofInstant(observation.dateObservation(), ZoneId.systemDefault());
        return previsions.stream()
                .min(Comparator.comparing(f -> Duration.between(moment, f.getDateCible()).abs()))
                .filter(f -> Duration.between(moment, f.getDateCible()).abs()
                        .compareTo(ForecastCorrectionServiceImpl.TOLERANCE) <= 0)
                .map(f -> observation.temperature() - f.getTemperature());
    }

    private void verifierRegles(ForecastAccuracy accuracy) {
        if (accuracy.getErreurMoyenne() == null) {
            throw new IllegalArgumentException("L'erreur moyenne est obligatoire");
        }
    }
}
