package tn.esprit.prevision.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.prevision.domain.ForecastAccuracy;

public interface IForecastAccuracyRepository extends JpaRepository<ForecastAccuracy, Long> {
    Optional<ForecastAccuracy> findFirstByCityIdAndForecastModel_IdModelOrderByIdAccuracyDesc(Long cityId, Long idModel);
    void deleteByCityId(Long cityId);
    void deleteByForecastModel_IdModel(Long idModel);
}
