package tn.esprit.air_et_sante.service;

import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;
import java.util.List;
import tn.esprit.air_et_sante.web.dto.PollutionSourceDTO;

public interface IPollutionSourceService {
    PollutionSourceDTO creer(PollutionSourceDTO dto);
    PollutionSourceDTO findById(Long id);
    List<PollutionSourceDTO> findAll();
    PollutionSourceDTO update(Long id, PollutionSourceDTO dto);
    void deleteById(Long id);

    // Affectation / désaffectation
    void affecterSourceAZone(Long sourceId, Long zoneId);
    void desaffecterSourceDeZone(Long sourceId);
    void affecterPolluantASource(Long sourceId, Long pollutantId);
    void desaffecterPolluantDeSource(Long sourceId, Long pollutantId);

    // ===================== Query Methods =====================

    List<PollutionSourceDTO> findByZone(Long zoneId);

    List<PollutionSourceDTO> findByType(TypeSourcePollution type);

    List<PollutionSourceDTO> findByPollutant(Long pollutantId);
}
