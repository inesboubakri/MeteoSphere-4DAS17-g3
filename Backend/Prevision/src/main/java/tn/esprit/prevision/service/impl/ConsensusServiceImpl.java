package tn.esprit.prevision.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;
import tn.esprit.prevision.config.RedisConfig;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.domain.ForecastAccuracy;
import tn.esprit.prevision.exception.ResourceNotFoundException;
import tn.esprit.prevision.repository.IForecastAccuracyRepository;
import tn.esprit.prevision.repository.IForecastRepository;
import tn.esprit.prevision.service.IConsensusService;
import tn.esprit.prevision.web.dto.ConsensusDTO;

/**
 * Consensus : au lieu de croire un seul modèle, on fait la moyenne de trois.
 * Un modèle qui s'est moins trompé (forecast_accuracy) compte plus : poids = 1 / erreur moyenne.
 */
@Service
@RefreshScope // relit prevision.consensus.ecart-max dans le Config Server sans redémarrer
@RequiredArgsConstructor
public class ConsensusServiceImpl implements IConsensusService {

    /** Nom enregistré dans forecast_models. */
    public static final List<String> MODELES = List.of("ECMWF", "GFS", "ICON");
    /** En dessous de 0,5 °C d'erreur, la différence entre deux modèles vient surtout du thermomètre. */
    private static final double ERREUR_MIN = 0.5;

    private final IForecastRepository forecastRepository;
    private final IForecastAccuracyRepository accuracyRepository;

    @Value("${prevision.consensus.ecart-max:3}")
    private double ecartMax;

    /** Vrai pour l'avis d'un seul modèle : il sert au calcul et n'est jamais envoyé aux autres services. */
    static boolean estUnAvis(Forecast f) {
        return f.getForecastModel() != null && MODELES.contains(f.getForecastModel().getNom());
    }

    @Override
    public void appliquer(Long cityId, List<Forecast> finales) {
        Map<String, Map<String, Double>> avis = new HashMap<>();
        forecastRepository.findByCity_IdCityAndDateCibleGreaterThanEqual(cityId, debutDuJour()).stream()
                .filter(ConsensusServiceImpl::estUnAvis)
                .forEach(f -> avis.computeIfAbsent(cle(f), k -> new HashMap<>())
                        .put(f.getForecastModel().getNom(), f.getTemperature()));
        Map<String, Double> erreurs = erreurs(cityId);
        for (Forecast f : finales) {
            Map<String, Double> temperatures = avis.get(cle(f));
            if (temperatures != null) { // sinon la valeur d'Open-Meteo est gardée
                f.setTemperature(ForecastCorrectionServiceImpl.arrondir(moyenne(temperatures, poids(temperatures, erreurs))));
            }
        }
    }

    @Override
    @CacheEvict(cacheNames = RedisConfig.PREVISIONS, allEntries = true)
    public void recalculer(Long cityId) {
        List<Forecast> finales = new ArrayList<>(forecastRepository
                .findByCity_IdCityAndForecastModel_NomAndDateCibleGreaterThanEqual(
                        cityId, ForecastImportServiceImpl.MODELE, debutDuJour()));
        appliquer(cityId, finales);
        forecastRepository.saveAll(finales);
    }

    @Override
    public ConsensusDTO consulter(Long idForecast) {
        Forecast finale = forecastRepository.findById(idForecast)
                .orElseThrow(() -> new ResourceNotFoundException("Prévision", idForecast));
        if (finale.getCity() == null || !estUnConsensus(finale)) {
            return new ConsensusDTO(finale.getTemperature(), null, true, List.of());
        }
        Long cityId = finale.getCity().getIdCity();
        Map<String, Double> temperatures = new HashMap<>();
        forecastRepository.findByCity_IdCityAndTypePrevisionAndDateCibleBetween(
                        cityId, finale.getTypePrevision(), finale.getDateCible(), finale.getDateCible()).stream()
                .filter(ConsensusServiceImpl::estUnAvis)
                .forEach(f -> temperatures.put(f.getForecastModel().getNom(), f.getTemperature()));
        if (temperatures.isEmpty()) {
            return new ConsensusDTO(finale.getTemperature(), null, true, List.of());
        }
        Map<String, Double> erreurs = erreurs(cityId);
        Map<String, Double> poids = poids(temperatures, erreurs);
        double ecart = ForecastCorrectionServiceImpl.arrondir(
                temperatures.values().stream().mapToDouble(t -> t).max().orElseThrow()
                        - temperatures.values().stream().mapToDouble(t -> t).min().orElseThrow());
        List<ConsensusDTO.Avis> avis = MODELES.stream().filter(temperatures::containsKey)
                .map(m -> new ConsensusDTO.Avis(m, temperatures.get(m),
                        ForecastCorrectionServiceImpl.arrondir(100 * poids.get(m)), erreurs.get(m)))
                .toList();
        return new ConsensusDTO(finale.getTemperature(), ecart, ecart <= ecartMax, avis);
    }

    private static boolean estUnConsensus(Forecast f) {
        return f.getForecastModel() != null && ForecastImportServiceImpl.MODELE.equals(f.getForecastModel().getNom());
    }

    /** Erreur moyenne connue de chaque modèle pour cette ville. */
    private Map<String, Double> erreurs(Long cityId) {
        Map<String, Double> erreurs = new HashMap<>();
        accuracyRepository.findByCityIdAndForecastModel_NomInOrderByIdAccuracy(cityId, MODELES)
                .forEach((ForecastAccuracy a) -> erreurs.put(a.getForecastModel().getNom(), a.getErreurMoyenne()));
        return erreurs;
    }

    /** Poids dont la somme vaut 1. Tant qu'un des modèles n'a pas été évalué, ils comptent tous pareil. */
    static Map<String, Double> poids(Map<String, Double> temperatures, Map<String, Double> erreurs) {
        boolean tousEvalues = erreurs.keySet().containsAll(temperatures.keySet());
        Map<String, Double> poids = new HashMap<>();
        temperatures.keySet().forEach(m -> poids.put(m, tousEvalues ? 1 / Math.max(erreurs.get(m), ERREUR_MIN) : 1));
        double total = poids.values().stream().mapToDouble(p -> p).sum();
        poids.replaceAll((m, p) -> p / total);
        return poids;
    }

    static double moyenne(Map<String, Double> temperatures, Map<String, Double> poids) {
        return temperatures.entrySet().stream().mapToDouble(e -> e.getValue() * poids.get(e.getKey())).sum();
    }

    private static LocalDateTime debutDuJour() {
        return LocalDate.now().atStartOfDay();
    }

    private static String cle(Forecast f) {
        return f.getTypePrevision() + "@" + f.getDateCible();
    }
}
