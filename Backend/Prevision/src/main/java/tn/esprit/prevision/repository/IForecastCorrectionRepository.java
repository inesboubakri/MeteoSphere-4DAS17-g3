package tn.esprit.prevision.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.prevision.domain.ForecastCorrection;

public interface IForecastCorrectionRepository extends JpaRepository<ForecastCorrection, Long> {
    Optional<ForecastCorrection> findByCityId(Long cityId);
    void deleteByCityId(Long cityId);
}
