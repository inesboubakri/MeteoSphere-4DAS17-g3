package tn.esprit.prevision.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.domain.enums.TypePrevision;

public interface IForecastRepository extends JpaRepository<Forecast, Long> {
    List<Forecast> findByCity_IdCityAndTypePrevisionAndDateCibleBetween(
            Long idCity, TypePrevision type, LocalDateTime debut, LocalDateTime fin);
    List<Forecast> findByCity_IdCityAndForecastModel_IdModelAndTypePrevision(
            Long idCity, Long idModel, TypePrevision type);
    List<Forecast> findByCity_IdCityAndForecastModel_IdModelAndDateCibleGreaterThanEqual(
            Long idCity, Long idModel, LocalDateTime debut);
    void deleteByCity_IdCity(Long idCity);
    void deleteByForecastModel_IdModel(Long idModel);
    void deleteByWeatherCondition_IdCondition(Long idCondition);
}
