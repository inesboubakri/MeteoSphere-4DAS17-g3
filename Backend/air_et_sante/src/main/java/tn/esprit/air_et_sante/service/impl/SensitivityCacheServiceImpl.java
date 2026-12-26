package tn.esprit.air_et_sante.service.impl;

import tn.esprit.air_et_sante.exception.ChampInvalideException;
import tn.esprit.air_et_sante.domain.enums.SituationSante;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import java.util.HashSet;
import java.util.Set;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.SensitivityCache;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.repository.ISensitivityCacheRepository;
import tn.esprit.air_et_sante.service.ISensitivityCacheService;
import tn.esprit.air_et_sante.web.dto.SensitivityCacheDTO;
import tn.esprit.air_et_sante.web.dto.StatistiqueProfilDTO;
import tn.esprit.air_et_sante.web.mapper.SensitivityCacheMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class SensitivityCacheServiceImpl implements ISensitivityCacheService {

    private static final String ENTITE_PROFIL = "SensitivityCache";

    private final ISensitivityCacheRepository sensitivityCacheRepository;
    private final IPollutantRepository pollutantRepository;
    private final SensitivityCacheMapper sensitivityCacheMapper;

    @Override
    public SensitivityCacheDTO creer(SensitivityCacheDTO dto) {
        if (dto.getId() != null) {
            throw new IllegalArgumentException(
                    "Un nouveau profil santé ne doit pas avoir d'identifiant");
        }
        validerUtilisateurSansProfil(dto.getUserId());
        validerAge(dto);
        SensitivityCache cache = sensitivityCacheMapper.toEntity(dto);
        if (cache.getSituations() == null) {
            cache.setSituations(new HashSet<>());
        }
        if (dto.getPollutantIds() != null) {
            cache.setPollutants(resoudrePolluants(dto.getPollutantIds()));
        }
        return enregistrer(cache);
    }

    @Override
    @Transactional(readOnly = true)
    public SensitivityCacheDTO findById(Long id) {
        return sensitivityCacheMapper.toDto(getCache(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SensitivityCacheDTO> findAll() {
        return sensitivityCacheRepository.findAll().stream()
                .map(sensitivityCacheMapper::toDto)
                .toList();
    }

    @Override
    public SensitivityCacheDTO update(Long id, SensitivityCacheDTO dto) {
        SensitivityCache existant = getCache(id);
        if (!dto.getUserId().equals(existant.getUserId())) {
            validerUtilisateurSansProfil(dto.getUserId());
        }
        validerAge(dto);
        existant.setUserId(dto.getUserId());
        existant.setProfil(dto.getProfil());
        existant.setAge(dto.getAge());
        existant.setSituations(dto.getSituations() == null ? new HashSet<>() : new HashSet<>(dto.getSituations()));
        if (dto.getPollutantIds() != null) {
            existant.setPollutants(resoudrePolluants(dto.getPollutantIds()));
        }
        return enregistrer(existant);
    }

    @Override
    public void deleteById(Long id) {
        if (!sensitivityCacheRepository.existsById(id)) {
            throw new ResourceNotFoundException(ENTITE_PROFIL, id);
        }
        sensitivityCacheRepository.deleteById(id);
    }

    // ===================== Affectation / désaffectation =====================

    @Override
    public void affecterPolluantAProfil(Long cacheId, Long pollutantId) {
        SensitivityCache cache = getCache(cacheId);
        Pollutant pollutant = getPollutant(pollutantId);

        if (cache.getPollutants().contains(pollutant)) {
            throw new IllegalArgumentException(
                    "Le polluant " + pollutantId + " est déjà rattaché au profil santé " + cacheId);
        }

        cache.getPollutants().add(pollutant);
        enregistrer(cache);
    }

    @Override
    public void desaffecterPolluantDeProfil(Long cacheId, Long pollutantId) {
        SensitivityCache cache = getCache(cacheId);

        if (!cache.getPollutants().remove(getPollutant(pollutantId))) {
            throw new IllegalArgumentException(
                    "Le polluant " + pollutantId + " n'est pas rattaché au profil santé " + cacheId);
        }

        enregistrer(cache);
    }

    // ========================================================================

    private SensitivityCacheDTO enregistrer(SensitivityCache cache) {
        cache.setDateMiseAJour(LocalDateTime.now(ZoneId.systemDefault()));
        return sensitivityCacheMapper.toDto(sensitivityCacheRepository.save(cache));
    }

    private SensitivityCache getCache(Long id) {
        return sensitivityCacheRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ENTITE_PROFIL, id));
    }

    /** L'âge doit être cohérent avec le profil et les situations choisis. */
    private void validerAge(SensitivityCacheDTO dto) {
        Integer age = dto.getAge();
        if (age == null) {
            throw new ChampInvalideException("age", "L'âge est obligatoire");
        }
        Set<SituationSante> situations = dto.getSituations() == null ? Set.of() : dto.getSituations();
        if (dto.getProfil() == ProfilSante.ENFANT && age >= 18) {
            throw new ChampInvalideException("age", "Le profil « Enfant » s'arrête à 17 ans");
        }
        if (dto.getProfil() == ProfilSante.ADULTE_SAIN && age < 18) {
            throw new ChampInvalideException("age", "Le profil « Adulte sain » commence à 18 ans");
        }
        if (dto.getProfil() == ProfilSante.PERSONNE_AGEE && age < 60) {
            throw new ChampInvalideException("age", "Le profil « Personne âgée » commence à 60 ans");
        }
        if (situations.contains(SituationSante.FEMME_ENCEINTE) && (age < 12 || age > 60)) {
            throw new ChampInvalideException("situations", "« Femme enceinte » ne correspond pas à cet âge");
        }
        if (situations.contains(SituationSante.TRAVAIL_DEHORS) && age < 16) {
            throw new ChampInvalideException("situations", "« Travail dehors » est possible à partir de 16 ans");
        }
    }

    private void validerUtilisateurSansProfil(Long userId) {
        if (sensitivityCacheRepository.existsByUserId(userId)) {
            throw new IllegalArgumentException(
                    "L'utilisateur " + userId + " a déjà un profil santé");
        }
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
    public Optional<SensitivityCacheDTO> findByUserId(Long userId) {
        return sensitivityCacheRepository.findByUserId(userId).map(sensitivityCacheMapper::toDto);
    }

    // ===================== JPQL =====================

    @Override
    @Transactional(readOnly = true)
    public List<StatistiqueProfilDTO> statistiquesParProfil() {
        return sensitivityCacheRepository.statistiquesParProfil();
    }
}
