package tn.esprit.air_et_sante.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.air_et_sante.domain.SensitivityCache;
import tn.esprit.air_et_sante.web.dto.StatistiqueProfilDTO;

public interface ISensitivityCacheRepository extends JpaRepository<SensitivityCache, Long> {

    Optional<SensitivityCache> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    // ===================== JPQL : agrégation =====================
    @Query("""
            SELECT new tn.esprit.air_et_sante.web.dto.StatistiqueProfilDTO(
                       s.profil, COUNT(s))
            FROM SensitivityCache s
            GROUP BY s.profil
            ORDER BY COUNT(s) DESC
            """)
    List<StatistiqueProfilDTO> statistiquesParProfil();
}
