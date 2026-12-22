package tn.esprit.air_et_sante.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.PollutionSource;
import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.repository.IPollutionSourceRepository;
import tn.esprit.air_et_sante.service.IPollutionSourceService;
import tn.esprit.air_et_sante.web.dto.PollutionSourceDTO;
import tn.esprit.air_et_sante.web.mapper.PollutionSourceMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class PollutionSourceServiceImpl implements IPollutionSourceService {

    private static final String ENTITE_SOURCE = "PollutionSource";

    private final IPollutionSourceRepository pollutionSourceRepository;
    private final IAirZoneRepository airZoneRepository;
    private final IPollutantRepository pollutantRepository;
    private final PollutionSourceMapper pollutionSourceMapper;

    @Override
    public PollutionSourceDTO creer(PollutionSourceDTO dto) {
        if (dto.getId() != null) {
            throw new IllegalArgumentException(
                    "Une nouvelle source de pollution ne doit pas avoir d'identifiant");
        }
        PollutionSource source = pollutionSourceMapper.toEntity(dto);
        source.setAirZone(resoudreZone(dto.getZoneId()));
        if (dto.getPollutantIds() != null) {
            source.setPollutants(resoudrePolluants(dto.getPollutantIds()));
        }
        PollutionSource saved = pollutionSourceRepository.save(source);
        return pollutionSourceMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PollutionSourceDTO findById(Long id) {
        return pollutionSourceMapper.toDto(getSource(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PollutionSourceDTO> findAll() {
        return pollutionSourceRepository.findAll().stream()
                .map(pollutionSourceMapper::toDto)
                .toList();
    }

    @Override
    public PollutionSourceDTO update(Long id, PollutionSourceDTO dto) {
        PollutionSource existante = getSource(id);
        existante.setNom(dto.getNom());
        existante.setType(dto.getType());
        existante.setLatitude(dto.getLatitude());
        existante.setLongitude(dto.getLongitude());
        existante.setTypeEmission(dto.getTypeEmission());
        existante.setAirZone(resoudreZone(dto.getZoneId()));
        if (dto.getPollutantIds() != null) {
            existante.setPollutants(resoudrePolluants(dto.getPollutantIds()));
        }
        return pollutionSourceMapper.toDto(pollutionSourceRepository.save(existante));
    }

    @Override
    public void deleteById(Long id) {
        if (!pollutionSourceRepository.existsById(id)) {
            throw new ResourceNotFoundException(ENTITE_SOURCE, id);
        }
        pollutionSourceRepository.deleteById(id);
    }

    // ===================== Affectation / désaffectation =====================

    @Override
    public void affecterSourceAZone(Long sourceId, Long zoneId) {
        PollutionSource source = getSource(sourceId);

        // PollutionSource porte la clé étrangère air_zone_id_zone : c'est le côté propriétaire
        source.setAirZone(resoudreZone(zoneId));
        pollutionSourceRepository.save(source);
    }

    @Override
    public void desaffecterSourceDeZone(Long sourceId) {
        PollutionSource source = getSource(sourceId);

        if (source.getAirZone() == null) {
            throw new IllegalArgumentException(
                    "La source " + sourceId + " n'est rattachée à aucune zone");
        }

        source.setAirZone(null);
        pollutionSourceRepository.save(source);
    }

    @Override
    public void affecterPolluantASource(Long sourceId, Long pollutantId) {
        PollutionSource source = getSource(sourceId);
        Pollutant pollutant = getPollutant(pollutantId);

        if (source.getPollutants().contains(pollutant)) {
            throw new IllegalArgumentException(
                    "Le polluant " + pollutantId + " est déjà rattaché à la source " + sourceId);
        }

        source.getPollutants().add(pollutant);
        pollutionSourceRepository.save(source);
    }

    @Override
    public void desaffecterPolluantDeSource(Long sourceId, Long pollutantId) {
        PollutionSource source = getSource(sourceId);

        if (!source.getPollutants().remove(getPollutant(pollutantId))) {
            throw new IllegalArgumentException(
                    "Le polluant " + pollutantId + " n'est pas rattaché à la source " + sourceId);
        }

        pollutionSourceRepository.save(source);
    }

    // ========================================================================

    private PollutionSource getSource(Long id) {
        return pollutionSourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ENTITE_SOURCE, id));
    }

    private AirZone resoudreZone(Long zoneId) {
        if (zoneId == null) {
            throw new IllegalArgumentException("La zone de la source est obligatoire");
        }
        return airZoneRepository.findById(zoneId)
                .orElseThrow(() -> new ResourceNotFoundException("AirZone", zoneId));
    }

    private List<Pollutant> resoudrePolluants(List<Long> pollutantIds) {
        List<Pollutant> pollutants = new ArrayList<>();
        for (Long pollutantId : new LinkedHashSet<>(pollutantIds)) { // sans doublon
            pollutants.add(getPollutant(pollutantId));
        }
        return pollutants;
    }

    private Pollutant getPollutant(Long pollutantId) {
        return pollutantRepository.findById(pollutantId)
                .orElseThrow(() -> new ResourceNotFoundException("Pollutant", pollutantId));
    }

    // ===================== Query Methods =====================

    @Override
    @Transactional(readOnly = true)
    public List<PollutionSourceDTO> findByZone(Long zoneId) {
        return pollutionSourceRepository.findByAirZone_IdZone(zoneId).stream()
                .map(pollutionSourceMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PollutionSourceDTO> findByType(TypeSourcePollution type) {
        return pollutionSourceRepository.findByType(type).stream()
                .map(pollutionSourceMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PollutionSourceDTO> findByPollutant(Long pollutantId) {
        return pollutionSourceRepository.findByPollutants_IdPollutant(pollutantId).stream()
                .map(pollutionSourceMapper::toDto)
                .toList();
    }
}
