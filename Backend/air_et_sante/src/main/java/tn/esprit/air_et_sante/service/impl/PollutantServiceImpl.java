package tn.esprit.air_et_sante.service.impl;

import tn.esprit.air_et_sante.exception.ChampInvalideException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.service.IPollutantService;
import tn.esprit.air_et_sante.web.dto.PollutantDTO;
import tn.esprit.air_et_sante.web.mapper.PollutantMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class PollutantServiceImpl implements IPollutantService {

    private final IPollutantRepository pollutantRepository;
    private final PollutantMapper pollutantMapper;

    @Override
    public PollutantDTO creer(PollutantDTO dto) {
        if (dto.getId() != null) {
            throw new IllegalArgumentException(
                    "Un nouveau polluant ne doit pas avoir d'identifiant");
        }
        validerSeuil(dto.getSeuilAlerte());
        validerUnique(null, dto);
        Pollutant pollutant = pollutantMapper.toEntity(dto);
        Pollutant saved = pollutantRepository.save(pollutant);
        return pollutantMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PollutantDTO findById(Long id) {
        return pollutantMapper.toDto(getPollutant(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PollutantDTO> findAll() {
        return pollutantRepository.findAll().stream()
                .map(pollutantMapper::toDto)
                .toList();
    }

    @Override
    public PollutantDTO update(Long id, PollutantDTO dto) {
        validerSeuil(dto.getSeuilAlerte());
        Pollutant existant = getPollutant(id);
        validerUnique(id, dto);
        existant.setNom(dto.getNom());
        existant.setSymbole(dto.getSymbole());
        existant.setUnite(dto.getUnite());
        existant.setEffetsSante(dto.getEffetsSante());
        existant.setSeuilAlerte(dto.getSeuilAlerte());
        // ni l'identifiant, ni les collections (orphanRemoval les supprimerait)
        return pollutantMapper.toDto(pollutantRepository.save(existant));
    }

    @Override
    public void deleteById(Long id) {
        Pollutant pollutant = getPollutant(id);
        // Pollutant n'est pas le côté propriétaire des ManyToMany : on retire d'abord les liens
        pollutant.getPollutionSources().forEach(s -> s.getPollutants().remove(pollutant));
        pollutant.getSensitivityCaches().forEach(c -> c.getPollutants().remove(pollutant));
        // cascade : les relevés et les conseils santé du polluant sont aussi supprimés
        pollutantRepository.delete(pollutant);
    }

    private Pollutant getPollutant(Long id) {
        return pollutantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pollutant", id));
    }

    private void validerUnique(Long id, PollutantDTO dto) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        for (Pollutant autre : pollutantRepository.findAll()) {
            if (!autre.getIdPollutant().equals(id)) {
                if (autre.getSymbole().equalsIgnoreCase(dto.getSymbole().trim())) {
                    erreurs.put("symbole", "Le polluant " + autre.getSymbole() + " existe déjà");
                }
                if (Textes.pareils(autre.getNom(), dto.getNom())) {
                    erreurs.put("nom", "Un polluant porte déjà ce nom");
                }
            }
        }
        if (!erreurs.isEmpty()) {
            throw new ChampInvalideException(erreurs);
        }
    }

    private void validerSeuil(Double seuilAlerte) {
        if (seuilAlerte == null || seuilAlerte <= 0) {
            throw new IllegalArgumentException("Le seuil d'alerte doit être strictement positif");
        }
    }

    // ===================== Query Methods =====================

    @Override
    @Transactional(readOnly = true)
    public List<PollutantDTO> findBySymbole(String symbole) {
        return pollutantRepository.findBySymboleIgnoreCase(symbole).stream()
                .map(pollutantMapper::toDto)
                .toList();
    }
}
