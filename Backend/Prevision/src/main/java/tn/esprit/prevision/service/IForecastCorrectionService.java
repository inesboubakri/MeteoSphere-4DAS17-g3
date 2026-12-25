package tn.esprit.prevision.service;

import java.time.Instant;
import java.util.List;
import tn.esprit.prevision.domain.ForecastCorrection;

public interface IForecastCorrectionService {
    ForecastCorrection findById(Long id);
    List<ForecastCorrection> findAll();
    ForecastCorrection update(Long id, ForecastCorrection correction);
    void deleteById(Long id);
    /** Remplace l'écart de la ville (créé s'il n'existe pas). */
    ForecastCorrection enregistrer(Long cityId, double ecart);
    /** Corrige les villes de la zone à partir d'une température mesurée. */
    void appliquerMesure(String zoneId, double temperature, Instant date);
}
