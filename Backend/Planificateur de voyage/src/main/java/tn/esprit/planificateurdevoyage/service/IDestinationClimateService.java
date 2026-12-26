package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;

public interface IDestinationClimateService {
    List<DestinationClimate> findAll();
    List<DestinationClimate> findByDestinationId(String destinationId);
    DestinationClimate findById(String id);
    DestinationClimate create(DestinationClimate climate);
    DestinationClimate update(String id, DestinationClimate climate);
    void deleteById(String id);
}
