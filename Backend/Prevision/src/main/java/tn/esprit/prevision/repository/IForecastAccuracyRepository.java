package tn.esprit.prevision.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.prevision.domain.ForecastAccuracy;

public interface IForecastAccuracyRepository extends JpaRepository<ForecastAccuracy, Long> {
    Optional<ForecastAccuracy> findFirstByCityIdAndForecastModel_IdModelOrderByIdAccuracyDesc(Long cityId, Long idModel);
    List<ForecastAccuracy> findByCityIdAndForecastModel_NomInOrderByIdAccuracy(Long cityId, List<String> noms);
    void deleteByCityId(Long cityId);
    void deleteByForecastModel_IdModel(Long idModel);
}
