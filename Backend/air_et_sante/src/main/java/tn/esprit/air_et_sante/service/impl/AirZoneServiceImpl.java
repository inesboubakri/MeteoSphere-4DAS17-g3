package tn.esprit.air_et_sante.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.enums.TypeZone;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.service.IAirZoneService;
import tn.esprit.air_et_sante.web.dto.AirZoneDTO;
import tn.esprit.air_et_sante.web.mapper.AirZoneMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class AirZoneServiceImpl implements IAirZoneService {

    private final IAirZoneRepository airZoneRepository;
    private final AirZoneMapper airZoneMapper;

    @Override
    public AirZoneDTO creer(AirZoneDTO dto) {
        if (dto.getId() != null) {
            throw new IllegalArgumentException(
                    "Une nouvelle zone ne doit pas avoir d'identifiant");
        }
        validerNom(dto);
        AirZone airZone = airZoneMapper.toEntity(dto);
        AirZone saved = airZoneRepository.save(airZone);
        return airZoneMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AirZoneDTO findById(Long id) {
        return airZoneMapper.toDto(getAirZone(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AirZoneDTO> findAll() {
        return airZoneRepository.findAll().stream()
                .map(airZoneMapper::toDto)
                .toList();
    }

    @Override
    public AirZoneDTO update(Long id, AirZoneDTO dto) {
        validerNom(dto);
        AirZone existante = getAirZone(id);
        existante.setNom(dto.getNom());
        existante.setLatitude(dto.getLatitude());
        existante.setLongitude(dto.getLongitude());
        existante.setType(dto.getType());
        // ni l'identifiant, ni les collections (orphanRemoval les supprimerait)
        return airZoneMapper.toDto(airZoneRepository.save(existante));
    }

    @Override
    public void deleteById(Long id) {
        if (!airZoneRepository.existsById(id)) {
            throw new ResourceNotFoundException("AirZone", id);
        }
        // cascade : les sources de pollution et les relevés de la zone sont aussi supprimés
        airZoneRepository.deleteById(id);
    }

    private AirZone getAirZone(Long id) {
        return airZoneRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AirZone", id));
    }

    private void validerNom(AirZoneDTO dto) {
        if (dto.getNom() == null || dto.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de la zone est obligatoire");
        }
    }

    // ===================== Query Methods =====================

    @Override
    @Transactional(readOnly = true)
    public List<AirZoneDTO> findByType(TypeZone type) {
        return airZoneRepository.findByType(type).stream()
                .map(airZoneMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AirZoneDTO> findByNomContaining(String nom) {
        return airZoneRepository.findByNomContainingIgnoreCase(nom).stream()
                .map(airZoneMapper::toDto)
                .toList();
    }
}
