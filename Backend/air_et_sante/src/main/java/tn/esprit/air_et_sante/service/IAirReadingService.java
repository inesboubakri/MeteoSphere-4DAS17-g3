package tn.esprit.air_et_sante.service;

import tn.esprit.air_et_sante.domain.AirReading;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.web.dto.AirReadingRequestDTO;
import tn.esprit.air_et_sante.web.dto.AirReadingResponseDTO;
import tn.esprit.air_et_sante.web.dto.PollutionMoyenneZoneDTO;
import tn.esprit.air_et_sante.web.dto.SyntheseZoneDTO;
import tn.esprit.air_et_sante.web.dto.TopZonePollueeDTO;
import tn.esprit.air_et_sante.web.dto.ZoneQualiteDTO;

public interface IAirReadingService {
    AirReadingResponseDTO creer(AirReadingRequestDTO dto);
    AirReadingResponseDTO findById(Long id);
    List<AirReadingResponseDTO> findAll();
    AirReadingResponseDTO update(Long id, AirReadingRequestDTO dto);
    void deleteById(Long id);

    // API externe Open-Meteo
    List<AirReadingResponseDTO> importerOpenMeteo(Long zoneId);

    /** Met à jour toutes les zones ; renvoie le nombre de relevés ajoutés. */
    int importerToutesLesZones();

    List<ZoneQualiteDTO> qualiteParZone();

    /** Sans aucune zone personnelle, même celles de l'utilisateur. */
    List<ZoneQualiteDTO> qualitePublique();

    /** Mesures actuelles d'un endroit quelconque, sans rien enregistrer. */
    List<AirReading> mesurer(double latitude, double longitude);

    // ===================== Query Methods =====================

    List<AirReadingResponseDTO> findByZone(Long zoneId);

    Page<AirReadingResponseDTO> findByIndice(IndiceQualiteAir indice, Pageable pageable);

    // ===================== JPQL =====================

    List<AirReadingResponseDTO> rechercherReleves(Long zoneId, Long pollutantId,
                                                  LocalDateTime dateDebut, LocalDateTime dateFin);

    List<AirReadingResponseDTO> derniersReleves(Long zoneId);

    List<PollutionMoyenneZoneDTO> pollutionMoyenneParZone();

    /** Résumé des derniers jours par zone et par polluant. */
    List<SyntheseZoneDTO> synthese(int jours);

    List<TopZonePollueeDTO> topZonesPolluees(Pageable pageable);
}
