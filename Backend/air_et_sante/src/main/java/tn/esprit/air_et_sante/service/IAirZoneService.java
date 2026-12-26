package tn.esprit.air_et_sante.service;

import tn.esprit.air_et_sante.web.dto.VerificationZoneDTO;
import tn.esprit.air_et_sante.web.dto.MaZoneDTO;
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

    // Zones personnelles
    AirZoneDTO ajouterAMesZones(MaZoneDTO dto);

    void retirerDeMesZones(Long id);

    // Appel synchrone (OpenFeign) vers le microservice Prévisions
    ZoneVentDTO findVent(Long id);

    // ===================== Query Methods =====================

    List<AirZoneDTO> findByType(TypeZone type);

    List<AirZoneDTO> findByNomContaining(String nom);

    /** Contrôle le nom et la position sans rien enregistrer ; id est absent pour une nouvelle zone. */
    VerificationZoneDTO verifier(Long id, String nom, double latitude, double longitude);
}
