package tn.esprit.air_et_sante.service;

import java.util.List;
import tn.esprit.air_et_sante.web.dto.PollutantDTO;

public interface IPollutantService {
    PollutantDTO creer(PollutantDTO dto);
    PollutantDTO findById(Long id);
    List<PollutantDTO> findAll();
    PollutantDTO update(Long id, PollutantDTO dto);
    void deleteById(Long id);

    // ===================== Query Methods =====================

    List<PollutantDTO> findBySymbole(String symbole);
}
