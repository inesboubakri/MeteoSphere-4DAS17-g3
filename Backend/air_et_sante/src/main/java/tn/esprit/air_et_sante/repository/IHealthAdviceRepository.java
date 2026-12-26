package tn.esprit.air_et_sante.repository;

import tn.esprit.air_et_sante.domain.enums.SituationSante;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.air_et_sante.domain.HealthAdvice;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;

public interface IHealthAdviceRepository extends JpaRepository<HealthAdvice, Long> {

    List<HealthAdvice> findByPollutant_IdPollutant(Long pollutantId);

    List<HealthAdvice> findByPollutantIsNullAndNiveauAndProfil(IndiceQualiteAir niveau, ProfilSante profil);

    boolean existsByPollutantIsNull();

    boolean existsBySituationIsNotNull();

    /**
     * Conseils généraux et personnels d'une personne : un critère vide convient à tout le monde.
     * age vaut -1 s'il est inconnu.
     */
    @Query("""
            SELECT a FROM HealthAdvice a
            WHERE a.niveau = :niveau
              AND (a.profil IS NULL OR a.profil = :profil)
              AND (a.pollutant IS NULL OR a.pollutant.idPollutant = :pollutantId)
              AND (a.situation IS NULL OR a.situation IN :situations)
              AND (a.ageMin IS NULL OR a.ageMin <= :age)
              AND (a.ageMax IS NULL OR (:age >= 0 AND a.ageMax >= :age))
            ORDER BY a.idAdvice
            """)
    List<HealthAdvice> pourPersonne(@Param("niveau") IndiceQualiteAir niveau, @Param("profil") ProfilSante profil,
                                    @Param("pollutantId") Long pollutantId, @Param("age") int age,
                                    @Param("situations") Collection<SituationSante> situations);

    List<HealthAdvice> findByNiveauAndProfil(IndiceQualiteAir niveau, ProfilSante profil);

    List<HealthAdvice> findByPollutant_IdPollutantAndNiveauAndProfil(
            Long pollutantId, IndiceQualiteAir niveau, ProfilSante profil);
}
