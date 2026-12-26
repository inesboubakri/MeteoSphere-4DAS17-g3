package tn.esprit.planificateurdevoyage.service.impl;

import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;
import tn.esprit.planificateurdevoyage.domain.enums.DestinationType;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.IDestinationClimateRepository;
import tn.esprit.planificateurdevoyage.repository.IDestinationRepository;
import tn.esprit.planificateurdevoyage.service.IDestinationService;

@Service
@RequiredArgsConstructor
public class DestinationServiceImpl implements IDestinationService {

    private final IDestinationRepository destinationRepository;
    private final IDestinationClimateRepository climateRepository;

    @Override
    public List<Destination> findAll() {
        return destinationRepository.findAll();
    }

    @Override
    public List<Destination> findByType(DestinationType type) {
        return destinationRepository.findByType(type);
    }

    @Override
    public Destination findById(String id) {
        return destinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Destination introuvable : " + id));
    }

    @Override
    public Destination create(Destination destination) {
        if (destination.getNom() == null || destination.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de la destination est obligatoire");
        }
        destination.setId(null);
        return destinationRepository.save(destination);
    }

    @Override
    public Destination update(String id, Destination destination) {
        Destination existing = findById(id);
        existing.setNom(destination.getNom());
        existing.setPays(destination.getPays());
        existing.setLatitude(destination.getLatitude());
        existing.setLongitude(destination.getLongitude());
        existing.setType(destination.getType());
        existing.setDescription(destination.getDescription());
        return destinationRepository.save(existing);
    }

    @Override
    public void deleteById(String id) {
        findById(id);
        destinationRepository.deleteById(id);
    }

    @Override
    public List<DestinationClimate> getBestPeriod(String destinationId) {
        findById(destinationId);
        return climateRepository.findByDestinationIdOrderByMoisAsc(destinationId).stream()
                .sorted(Comparator.comparing(
                        DestinationClimate::getScoreSaison,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }
}
