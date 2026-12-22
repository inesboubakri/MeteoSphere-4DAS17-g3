package tn.esprit.air_et_sante.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.HealthAdvice;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.SensitivityCache;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.IAirReadingRepository;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IHealthAdviceRepository;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.repository.ISensitivityCacheRepository;
import tn.esprit.air_et_sante.service.IHealthAdviceService;
import tn.esprit.air_et_sante.service.factory.IndiceStrategyFactory;
import tn.esprit.air_et_sante.web.dto.ConseilPersonnaliseDTO;
import tn.esprit.air_et_sante.web.dto.HealthAdviceDTO;
import tn.esprit.air_et_sante.web.mapper.HealthAdviceMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class HealthAdviceServiceImpl implements IHealthAdviceService {

    private final IHealthAdviceRepository healthAdviceRepository;
    private final IPollutantRepository pollutantRepository;
    private final ISensitivityCacheRepository sensitivityCacheRepository;
    private final IAirZoneRepository airZoneRepository;
    private final IAirReadingRepository airReadingRepository;
    private final HealthAdviceMapper healthAdviceMapper;
    private final IndiceStrategyFactory indiceStrategyFactory;

    @Override
    public HealthAdviceDTO creer(HealthAdviceDTO dto) {
        if (dto.getId() != null) {
            throw new IllegalArgumentException(
                    "Un nouveau conseil santé ne doit pas avoir d'identifiant");
        }
        HealthAdvice healthAdvice = healthAdviceMapper.toEntity(dto);
        healthAdvice.setPollutant(resoudrePolluant(dto.getPollutantId())); // 404 si polluant inexistant
        HealthAdvice saved = healthAdviceRepository.save(healthAdvice);
        return healthAdviceMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public HealthAdviceDTO findById(Long id) {
        return healthAdviceMapper.toDto(getHealthAdvice(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HealthAdviceDTO> findAll() {
        return healthAdviceRepository.findAll().stream()
                .map(healthAdviceMapper::toDto)
                .toList();
    }

    @Override
    public HealthAdviceDTO update(Long id, HealthAdviceDTO dto) {
        HealthAdvice existant = getHealthAdvice(id);
        existant.setNiveau(dto.getNiveau());
        existant.setProfil(dto.getProfil());
        existant.setMessage(dto.getMessage());
        existant.setPollutant(resoudrePolluant(dto.getPollutantId()));
        return healthAdviceMapper.toDto(healthAdviceRepository.save(existant));
    }

    @Override
    public void deleteById(Long id) {
        if (!healthAdviceRepository.existsById(id)) {
            throw new ResourceNotFoundException("HealthAdvice", id);
        }
        healthAdviceRepository.deleteById(id);
    }

    private HealthAdvice getHealthAdvice(Long id) {
        return healthAdviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("HealthAdvice", id));
    }

    private Pollutant resoudrePolluant(Long pollutantId) {
        if (pollutantId == null) {
            throw new IllegalArgumentException("Le polluant du conseil santé est obligatoire");
        }
        return pollutantRepository.findById(pollutantId)
                .orElseThrow(() -> new ResourceNotFoundException("Pollutant", pollutantId));
    }

    // ===================== Query Methods =====================

    @Override
    @Transactional(readOnly = true)
    public List<HealthAdviceDTO> findByPollutant(Long pollutantId) {
        return healthAdviceRepository.findByPollutant_IdPollutant(pollutantId).stream()
                .map(healthAdviceMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HealthAdviceDTO> findByNiveauAndProfil(IndiceQualiteAir niveau, ProfilSante profil) {
        return healthAdviceRepository.findByNiveauAndProfil(niveau, profil).stream()
                .map(healthAdviceMapper::toDto)
                .toList();
    }

    // ===================== Conseils personnalisés (pattern Strategy) =====================

    @Override
    @Transactional(readOnly = true)
    public List<ConseilPersonnaliseDTO> conseilsPersonnalises(Long userId, Long zoneId) {
        SensitivityCache cache = sensitivityCacheRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil santé de l'utilisateur", userId));
        if (!airZoneRepository.existsById(zoneId)) {
            throw new ResourceNotFoundException("AirZone", zoneId);
        }
        return airReadingRepository.derniersReleves(zoneId).stream()
                .map(releve -> toConseil(cache, releve))
                .toList();
    }

    /**
     * Le niveau est recalculé avec la stratégie du profil : pour une même concentration,
     * un asthmatique peut être en MAUVAIS alors qu'un adulte sain est en MOYEN.
     */
    private ConseilPersonnaliseDTO toConseil(SensitivityCache cache, AirReading releve) {
        Pollutant pollutant = releve.getPollutant();
        IndiceQualiteAir niveau = indiceStrategyFactory.resoudre(cache.getProfil())
                .calculerIndice(pollutant, releve);
        List<String> messages = healthAdviceRepository.findByPollutant_IdPollutantAndNiveauAndProfil(
                        pollutant.getIdPollutant(), niveau, cache.getProfil()).stream()
                .map(HealthAdvice::getMessage)
                .toList();
        return new ConseilPersonnaliseDTO(pollutant.getIdPollutant(), pollutant.getSymbole(),
                releve.getConcentration(), releve.getDateMesure(), niveau,
                cache.getPollutants().contains(pollutant), messages);
    }
}
