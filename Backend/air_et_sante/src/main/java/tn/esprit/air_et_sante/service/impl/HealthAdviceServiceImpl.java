package tn.esprit.air_et_sante.service.impl;

import tn.esprit.air_et_sante.exception.ChampInvalideException;
import java.util.Comparator;
import java.util.Objects;
import java.util.Set;
import java.util.Optional;
import tn.esprit.air_et_sante.service.strategy.NiveauAir;
import tn.esprit.air_et_sante.web.dto.ConseilDuJourDTO;
import tn.esprit.air_et_sante.config.UtilisateurCourant;
import tn.esprit.air_et_sante.service.strategy.CalculNiveauAir;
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
    private final CalculNiveauAir calculNiveauAir;
    private final UtilisateurCourant utilisateurCourant;

    @Override
    public HealthAdviceDTO creer(HealthAdviceDTO dto) {
        if (dto.getId() != null) {
            throw new IllegalArgumentException(
                    "Un nouveau conseil santé ne doit pas avoir d'identifiant");
        }
        controler(null, dto);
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
        controler(id, dto);
        existant.setNiveau(dto.getNiveau());
        existant.setProfil(dto.getProfil());
        existant.setSituation(dto.getSituation());
        existant.setAgeMin(dto.getAgeMin());
        existant.setAgeMax(dto.getAgeMax());
        existant.setMessage(dto.getMessage());
        existant.setSource(dto.getSource());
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
            return null; // conseil général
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

    // ===================== Conseils du jour =====================

    @Override
    @Transactional(readOnly = true)
    public ConseilDuJourDTO conseilDuJour(Long zoneId) {
        verifierZone(zoneId);
        return conseilDuJour(airReadingRepository.derniersReleves(zoneId));
    }

    /** D'abord les conseils généraux, puis ceux qui dépendent du profil, de l'âge, des situations et du polluant. */
    @Override
    @Transactional(readOnly = true)
    public ConseilDuJourDTO conseilDuJour(List<AirReading> releves) {
        Optional<SensitivityCache> personne = utilisateurCourant.id().flatMap(sensitivityCacheRepository::findByUserId);
        ProfilSante profil = personne.map(SensitivityCache::getProfil).orElse(ProfilSante.ADULTE_SAIN);
        Integer age = personne.map(SensitivityCache::getAge).orElse(null);
        Optional<NiveauAir> air = calculNiveauAir.calculer(releves,
                personne.map(SensitivityCache::profilDeCalcul).orElse(ProfilSante.ADULTE_SAIN));
        if (air.isEmpty()) {
            return new ConseilDuJourDTO(profil, personne.isPresent(), age, null, null, List.of());
        }
        IndiceQualiteAir niveau = air.get().niveau();
        Pollutant pollutant = air.get().pire().getPollutant();
        List<ConseilDuJourDTO.Message> messages = healthAdviceRepository.pourPersonne(niveau, profil,
                        pollutant.getIdPollutant(), age == null ? -1 : age,
                        personne.map(SensitivityCache::getSituations).orElse(Set.of())).stream()
                .map(a -> new ConseilDuJourDTO.Message(a.getMessage(), a.getSource(), a.getProfil(), a.getSituation(),
                        a.getAgeMin(), a.getAgeMax(), a.getPollutant() == null ? null : a.getPollutant().getSymbole()))
                .sorted(Comparator.comparing(m -> !m.general()))
                .toList();
        return new ConseilDuJourDTO(profil, personne.isPresent(), age, niveau, pollutant.getSymbole(), messages);
    }

    @Override
    @Transactional(readOnly = true)
    public String conseilGeneral(IndiceQualiteAir niveau, ProfilSante profil) {
        return healthAdviceRepository.findByPollutantIsNullAndNiveauAndProfil(niveau, profil).stream()
                .filter(a -> a.getSituation() == null && a.getAgeMin() == null && a.getAgeMax() == null)
                .map(HealthAdvice::getMessage).findFirst().orElse(null);
    }

    /** Âges dans le bon ordre, et pas deux fois le même texte pour les mêmes personnes. */
    private void controler(Long id, HealthAdviceDTO dto) {
        if (dto.getAgeMin() != null && dto.getAgeMax() != null && dto.getAgeMin() > dto.getAgeMax()) {
            throw new ChampInvalideException("ageMax", "L'âge maximum doit être supérieur à l'âge minimum");
        }
        boolean doublon = healthAdviceRepository.findAll().stream().filter(a -> !a.getIdAdvice().equals(id))
                .anyMatch(a -> a.getNiveau() == dto.getNiveau() && a.getProfil() == dto.getProfil()
                        && a.getSituation() == dto.getSituation()
                        && Objects.equals(a.getPollutant() == null ? null : a.getPollutant().getIdPollutant(), dto.getPollutantId())
                        && Textes.pareils(a.getMessage(), dto.getMessage()));
        if (doublon) {
            throw new ChampInvalideException("message", "Ce conseil existe déjà pour ce niveau et ces personnes");
        }
    }

    private void verifierZone(Long zoneId) {
        if (airZoneRepository.findById(zoneId).filter(utilisateurCourant::peutVoir).isEmpty()) {
            throw new ResourceNotFoundException("AirZone", zoneId);
        }
    }

    // ===================== Conseils personnalisés (pattern Strategy) =====================

    @Override
    @Transactional(readOnly = true)
    public List<ConseilPersonnaliseDTO> conseilsPersonnalises(Long userId, Long zoneId) {
        SensitivityCache cache = sensitivityCacheRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil santé de l'utilisateur", userId));
        verifierZone(zoneId);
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
        IndiceQualiteAir niveau = indiceStrategyFactory.resoudre(cache.profilDeCalcul())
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
