package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;
import tn.esprit.planificateurdevoyage.domain.enums.DestinationType;

public interface IDestinationService {
    List<Destination> findAll();
    List<Destination> findByType(DestinationType type);
    Destination findById(String id);
    Destination create(Destination destination);
    Destination update(String id, Destination destination);
    void deleteById(String id);
    List<DestinationClimate> getBestPeriod(String destinationId);
}
