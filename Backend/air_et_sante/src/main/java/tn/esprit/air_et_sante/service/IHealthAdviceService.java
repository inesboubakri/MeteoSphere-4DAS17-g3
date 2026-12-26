package tn.esprit.air_et_sante.service;

import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.web.dto.ConseilDuJourDTO;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.web.dto.ConseilPersonnaliseDTO;
import java.util.List;
import tn.esprit.air_et_sante.web.dto.HealthAdviceDTO;

public interface IHealthAdviceService {
    HealthAdviceDTO creer(HealthAdviceDTO dto);
    HealthAdviceDTO findById(Long id);
    List<HealthAdviceDTO> findAll();
    HealthAdviceDTO update(Long id, HealthAdviceDTO dto);
    void deleteById(Long id);

    // ===================== Query Methods =====================

    List<HealthAdviceDTO> findByPollutant(Long pollutantId);

    List<HealthAdviceDTO> findByNiveauAndProfil(IndiceQualiteAir niveau, ProfilSante profil);

    /** Conseils de l'utilisateur connecté pour le niveau actuel, d'après les derniers relevés d'un lieu. */
    ConseilDuJourDTO conseilDuJour(List<AirReading> releves);

    ConseilDuJourDTO conseilDuJour(Long zoneId);

    /** Premier conseil général, ou null. */
    String conseilGeneral(IndiceQualiteAir niveau, ProfilSante profil);

    // Conseils adaptés au profil santé d'un utilisateur dans une zone (pattern Strategy)
    List<ConseilPersonnaliseDTO> conseilsPersonnalises(Long userId, Long zoneId);
}
