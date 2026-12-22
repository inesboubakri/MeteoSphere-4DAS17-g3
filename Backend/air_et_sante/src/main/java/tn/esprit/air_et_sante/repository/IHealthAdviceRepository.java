package tn.esprit.air_et_sante.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.air_et_sante.domain.HealthAdvice;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;

public interface IHealthAdviceRepository extends JpaRepository<HealthAdvice, Long> {

    List<HealthAdvice> findByPollutant_IdPollutant(Long pollutantId);

    List<HealthAdvice> findByNiveauAndProfil(IndiceQualiteAir niveau, ProfilSante profil);

    List<HealthAdvice> findByPollutant_IdPollutantAndNiveauAndProfil(
            Long pollutantId, IndiceQualiteAir niveau, ProfilSante profil);
}
