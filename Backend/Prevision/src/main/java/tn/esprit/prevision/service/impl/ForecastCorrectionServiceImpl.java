package tn.esprit.prevision.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.config.RedisConfig;
import tn.esprit.prevision.domain.City;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.domain.ForecastAccuracy;
import tn.esprit.prevision.domain.ForecastCorrection;
import tn.esprit.prevision.domain.enums.TypePrevision;
import tn.esprit.prevision.exception.ResourceNotFoundException;
import tn.esprit.prevision.producer.ForecastProducer;
import tn.esprit.prevision.repository.ICityRepository;
import tn.esprit.prevision.repository.IForecastAccuracyRepository;
import tn.esprit.prevision.repository.IForecastCorrectionRepository;
import tn.esprit.prevision.repository.IForecastRepository;
import tn.esprit.prevision.service.IConsensusService;
import tn.esprit.prevision.service.IForecastCorrectionService;

@Slf4j
@Service
@RequiredArgsConstructor
public class ForecastCorrectionServiceImpl implements IForecastCorrectionService {

    /** Une mesure est comparée à la prévision horaire la plus proche, à 90 minutes maximum. */
    static final Duration TOLERANCE = Duration.ofMinutes(90);
    static final double ECART_MAX = 10;

    private final IForecastCorrectionRepository correctionRepository;
    private final ICityRepository cityRepository;
    private final IForecastRepository forecastRepository;
    private final ForecastProducer forecastProducer;
    private final IForecastAccuracyRepository accuracyRepository;
    private final IConsensusService consensusService;

    @Override
    public ForecastCorrection findById(Long id) {
        return correctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Correction", id));
    }

    @Override
    public List<ForecastCorrection> findAll() {
        return correctionRepository.findAll();
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public ForecastCorrection update(Long id, ForecastCorrection correction) {
        Double ecart = correction.getEcartTemperature();
        if (ecart == null || Math.abs(ecart) > ECART_MAX) {
            throw new IllegalArgumentException("L'écart de température doit être compris entre -10 et 10 °C");
        }
        ForecastCorrection existante = findById(id);
        existante.setEcartTemperature(ecart);
        return correctionRepository.save(existante);
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public void deleteById(Long id) {
        if (!correctionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Correction", id);
        }
        correctionRepository.deleteById(id);
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public ForecastCorrection enregistrer(Long cityId, double ecart) {
        ForecastCorrection correction = correctionRepository.findByCityId(cityId).orElseGet(ForecastCorrection::new);
        correction.setCityId(cityId);
        correction.setEcartTemperature(arrondir(Math.clamp(ecart, -ECART_MAX, ECART_MAX)));
        return correctionRepository.save(correction);
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public void appliquerMesure(String zoneId, double temperature, Instant date) {
        LocalDateTime moment = LocalDateTime.ofInstant(date, ZoneId.systemDefault());
        for (City city : cityRepository.findAll().stream().filter(c -> c.couvre(zoneId)).toList()) {
            // La même mesure note d'abord chaque modèle du consensus : les plus précis compteront plus
            List<Forecast> avis = proches(city, moment).stream().filter(ConsensusServiceImpl::estUnAvis).toList();
            ConsensusServiceImpl.MODELES.forEach(nom -> laPlusProche(avis, moment,
                    f -> nom.equals(f.getForecastModel().getNom())).ifPresent(f -> noter(city, f, temperature)));
            if (!avis.isEmpty()) {
                consensusService.recalculer(city.getIdCity());
            }
            // puis elle corrige la prévision finale
            laPlusProche(proches(city, moment), moment, f -> !ConsensusServiceImpl.estUnAvis(f))
                    .ifPresentOrElse(f -> corriger(city, f, temperature),
                            () -> log.info("Aucune prévision horaire proche de {} pour {}", moment, city.getNom()));
        }
    }

    private List<Forecast> proches(City city, LocalDateTime moment) {
        return forecastRepository.findByCity_IdCityAndTypePrevisionAndDateCibleBetween(
                city.getIdCity(), TypePrevision.HORAIRE, moment.minus(TOLERANCE), moment.plus(TOLERANCE));
    }

    private static Optional<Forecast> laPlusProche(List<Forecast> previsions, LocalDateTime moment, Predicate<Forecast> filtre) {
        return previsions.stream().filter(filtre)
                .min(Comparator.comparing(f -> Duration.between(moment, f.getDateCible()).abs()));
    }

    /** Précision d'un modèle : moyenne entre l'ancienne valeur et cette mesure. */
    private void noter(City city, Forecast avis, double mesuree) {
        double erreur = Math.abs(mesuree - avis.getTemperature());
        double precise = erreur <= ForecastAccuracyServiceImpl.SEUIL_PRECISION ? 100 : 0;
        ForecastAccuracy precision = accuracyRepository.findFirstByCityIdAndForecastModel_IdModelOrderByIdAccuracyDesc(
                city.getIdCity(), avis.getForecastModel().getIdModel()).orElseGet(ForecastAccuracy::new);
        precision.setCityId(city.getIdCity());
        precision.setForecastModel(avis.getForecastModel());
        precision.setDateEvaluation(LocalDate.now());
        precision.setErreurMoyenne(moyenne(precision.getErreurMoyenne(), erreur));
        precision.setTauxPrecision(moyenne(precision.getTauxPrecision(), precise));
        accuracyRepository.save(precision);
    }

    private static double moyenne(Double ancienne, double nouvelle) {
        return arrondir(ancienne == null ? nouvelle : (ancienne + nouvelle) / 2);
    }

    private void corriger(City city, Forecast forecast, double mesuree) {
        double ecart = mesuree - forecast.getTemperature();
        // Moyenne avec l'ancien écart : une mesure isolée ne fait pas basculer toutes les prévisions.
        double lisse = correctionRepository.findByCityId(city.getIdCity())
                .map(c -> (c.getEcartTemperature() + ecart) / 2).orElse(ecart);
        ForecastCorrection correction = enregistrer(city.getIdCity(), lisse);
        forecast.setTemperatureCorrigee(arrondir(forecast.getTemperature() + correction.getEcartTemperature()));
        forecastProducer.publier(forecast, "CORRECTION");
    }

    static double arrondir(double valeur) {
        return Math.round(valeur * 10) / 10.0;
    }
}
