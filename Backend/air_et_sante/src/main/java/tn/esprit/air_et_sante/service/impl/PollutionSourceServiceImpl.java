package tn.esprit.air_et_sante.service.impl;

import tn.esprit.air_et_sante.exception.ChampInvalideException;
import java.util.LinkedHashMap;
import java.util.Map;
import tn.esprit.air_et_sante.config.UtilisateurCourant;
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
    private static final int DISTANCE_MAX_KM = 50;

    private final IPollutionSourceRepository pollutionSourceRepository;
    private final IAirZoneRepository airZoneRepository;
    private final IPollutantRepository pollutantRepository;
    private final PollutionSourceMapper pollutionSourceMapper;
    private final UtilisateurCourant utilisateurCourant;

    @Override
    public PollutionSourceDTO creer(PollutionSourceDTO dto) {
        if (dto.getId() != null) {
            throw new IllegalArgumentException(
                    "Une nouvelle source de pollution ne doit pas avoir d'identifiant");
        }
        AirZone zone = resoudreZone(dto.getZoneId());
        controler(null, dto.getNom(), dto.getLatitude(), dto.getLongitude(), zone);
        PollutionSource source = pollutionSourceMapper.toEntity(dto);
        source.setAirZone(zone);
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
                .filter(s -> utilisateurCourant.peutVoir(s.getAirZone()))
                .map(pollutionSourceMapper::toDto)
                .toList();
    }

    @Override
    public PollutionSourceDTO update(Long id, PollutionSourceDTO dto) {
        PollutionSource existante = getSource(id);
        AirZone zone = resoudreZone(dto.getZoneId());
        controler(id, dto.getNom(), dto.getLatitude(), dto.getLongitude(), zone);
        existante.setNom(dto.getNom());
        existante.setType(dto.getType());
        existante.setLatitude(dto.getLatitude());
        existante.setLongitude(dto.getLongitude());
        existante.setTypeEmission(dto.getTypeEmission());
        existante.setAirZone(zone);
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
        AirZone zone = resoudreZone(zoneId);
        controler(sourceId, source.getNom(), source.getLatitude(), source.getLongitude(), zone);
        source.setAirZone(zone);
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

    /** Pas de doublon dans la zone, et une source ne peut pas être à l'autre bout du pays. */
    private void controler(Long id, String nom, Double latitude, Double longitude, AirZone zone) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (pollutionSourceRepository.findByAirZone_IdZone(zone.getIdZone()).stream()
                .anyMatch(s -> !s.getIdSource().equals(id) && Textes.pareils(s.getNom(), nom))) {
            erreurs.put("nom", "Cette zone a déjà une source qui porte ce nom");
        }
        double distance = LieuServiceImpl.distanceKm(latitude, longitude, zone.getLatitude(), zone.getLongitude());
        if (distance > DISTANCE_MAX_KM) {
            erreurs.put("latitude", "La source est à " + Math.round(distance) + " km de " + zone.getNom()
                    + " : " + DISTANCE_MAX_KM + " km au maximum");
        }
        if (!erreurs.isEmpty()) {
            throw new ChampInvalideException(erreurs);
        }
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
