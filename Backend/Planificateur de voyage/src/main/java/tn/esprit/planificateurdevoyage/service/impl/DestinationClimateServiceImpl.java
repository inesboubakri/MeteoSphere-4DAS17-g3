package tn.esprit.planificateurdevoyage.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.IDestinationClimateRepository;
import tn.esprit.planificateurdevoyage.repository.IDestinationRepository;
import tn.esprit.planificateurdevoyage.service.IDestinationClimateService;

@Service
@RequiredArgsConstructor
public class DestinationClimateServiceImpl implements IDestinationClimateService {

    private final IDestinationClimateRepository climateRepository;
    private final IDestinationRepository destinationRepository;

    @Override
    public List<DestinationClimate> findAll() {
        return climateRepository.findAll();
    }

    @Override
    public List<DestinationClimate> findByDestinationId(String destinationId) {
        return climateRepository.findByDestinationIdOrderByMoisAsc(destinationId);
    }

    @Override
    public DestinationClimate findById(String id) {
        return climateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Climat de destination introuvable : " + id));
    }

    @Override
    public DestinationClimate create(DestinationClimate climate) {
        if (climate.getMois() == null || climate.getMois() < 1 || climate.getMois() > 12) {
            throw new IllegalArgumentException("Le mois doit être compris entre 1 et 12");
        }
        climate.setId(null);
        if (climate.getDestination() != null && climate.getDestination().getId() != null) {
            Destination dest = destinationRepository.findById(climate.getDestination().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Destination introuvable : " + climate.getDestination().getId()));
            climate.setDestination(dest);
        }
        return climateRepository.save(climate);
    }

    @Override
    public DestinationClimate update(String id, DestinationClimate climate) {
        DestinationClimate existing = findById(id);
        existing.setMois(climate.getMois());
        existing.setTemperatureMoyenne(climate.getTemperatureMoyenne());
        existing.setPluieMoyenne(climate.getPluieMoyenne());
        existing.setEnsoleillement(climate.getEnsoleillement());
        existing.setScoreSaison(climate.getScoreSaison());
        if (climate.getDestination() != null && climate.getDestination().getId() != null) {
            Destination dest = destinationRepository.findById(climate.getDestination().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Destination introuvable : " + climate.getDestination().getId()));
            existing.setDestination(dest);
        }
        return climateRepository.save(existing);
    }

    @Override
    public void deleteById(String id) {
        findById(id);
        climateRepository.deleteById(id);
    }
}
