package tn.esprit.air_et_sante.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.air_et_sante.domain.PollutionSource;
import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;

public interface IPollutionSourceRepository extends JpaRepository<PollutionSource, Long> {

    List<PollutionSource> findByAirZone_IdZone(Long zoneId);

    List<PollutionSource> findByType(TypeSourcePollution type);

    List<PollutionSource> findByPollutants_IdPollutant(Long pollutantId);
}
