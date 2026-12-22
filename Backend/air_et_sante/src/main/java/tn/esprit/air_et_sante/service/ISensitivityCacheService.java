package tn.esprit.air_et_sante.service;

import java.util.Optional;
import tn.esprit.air_et_sante.web.dto.StatistiqueProfilDTO;
import java.util.List;
import tn.esprit.air_et_sante.web.dto.SensitivityCacheDTO;

public interface ISensitivityCacheService {
    SensitivityCacheDTO creer(SensitivityCacheDTO dto);
    SensitivityCacheDTO findById(Long id);
    List<SensitivityCacheDTO> findAll();
    SensitivityCacheDTO update(Long id, SensitivityCacheDTO dto);
    void deleteById(Long id);

    // Affectation / désaffectation
    void affecterPolluantAProfil(Long cacheId, Long pollutantId);
    void desaffecterPolluantDeProfil(Long cacheId, Long pollutantId);

    // ===================== Query Methods =====================

    Optional<SensitivityCacheDTO> findByUserId(Long userId);

    // ===================== JPQL =====================

    List<StatistiqueProfilDTO> statistiquesParProfil();
}
