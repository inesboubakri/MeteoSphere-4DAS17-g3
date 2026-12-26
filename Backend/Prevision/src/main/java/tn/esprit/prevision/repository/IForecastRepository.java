package tn.esprit.prevision.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.domain.enums.TypePrevision;

public interface IForecastRepository extends JpaRepository<Forecast, Long> {
    List<Forecast> findByCity_IdCityAndTypePrevisionAndDateCibleBetween(
            Long idCity, TypePrevision type, LocalDateTime debut, LocalDateTime fin);
    List<Forecast> findByCity_IdCityAndForecastModel_IdModelAndTypePrevision(
            Long idCity, Long idModel, TypePrevision type);
    List<Forecast> findByCity_IdCityAndForecastModel_IdModelAndDateCibleGreaterThanEqual(
            Long idCity, Long idModel, LocalDateTime debut);
    List<Forecast> findByCity_IdCityAndDateCibleGreaterThanEqual(Long idCity, LocalDateTime debut);
    List<Forecast> findByCity_IdCityAndForecastModel_NomAndDateCibleGreaterThanEqual(
            Long idCity, String nom, LocalDateTime debut);
    /** Toutes les prévisions, sans celles des modèles donnés. */
    @Query("select f from Forecast f left join f.forecastModel m where m is null or m.nom not in :noms order by f.idForecast")
    List<Forecast> findAllSaufModeles(List<String> noms);
    void deleteByCity_IdCity(Long idCity);
    void deleteByForecastModel_IdModel(Long idModel);
    void deleteByWeatherCondition_IdCondition(Long idCondition);
}
