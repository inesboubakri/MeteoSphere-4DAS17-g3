package tn.esprit.air_et_sante.service;

import tn.esprit.air_et_sante.domain.enums.TypeZone;
import java.util.List;
import tn.esprit.air_et_sante.web.dto.AirZoneDTO;
import tn.esprit.air_et_sante.web.dto.ZoneVentDTO;

public interface IAirZoneService {
    AirZoneDTO creer(AirZoneDTO dto);
    AirZoneDTO findById(Long id);
    List<AirZoneDTO> findAll();
    AirZoneDTO update(Long id, AirZoneDTO dto);
    void deleteById(Long id);

    // Appel synchrone (OpenFeign) vers le microservice Prévisions
    ZoneVentDTO findVent(Long id);

    // ===================== Query Methods =====================

    List<AirZoneDTO> findByType(TypeZone type);

    List<AirZoneDTO> findByNomContaining(String nom);
}
