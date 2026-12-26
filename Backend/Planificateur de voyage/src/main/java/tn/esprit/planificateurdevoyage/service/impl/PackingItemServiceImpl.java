package tn.esprit.planificateurdevoyage.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.planificateurdevoyage.domain.PackingItem;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.IPackingItemRepository;
import tn.esprit.planificateurdevoyage.repository.ITripRepository;
import tn.esprit.planificateurdevoyage.service.IPackingItemService;

@Service
@RequiredArgsConstructor
public class PackingItemServiceImpl implements IPackingItemService {

    private final IPackingItemRepository packingItemRepository;
    private final ITripRepository tripRepository;

    @Override
    public List<PackingItem> findAll() {
        return packingItemRepository.findAll();
    }

    @Override
    public List<PackingItem> findByTripId(String tripId) {
        return packingItemRepository.findByTripId(tripId);
    }

    @Override
    public PackingItem findById(String id) {
        return packingItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Élément de valise introuvable : " + id));
    }

    @Override
    public PackingItem create(PackingItem packingItem) {
        if (packingItem.getObjet() == null || packingItem.getObjet().isBlank()) {
            throw new IllegalArgumentException("Le nom de l'objet est obligatoire");
        }
        packingItem.setId(null);
        if (packingItem.getCoche() == null) {
            packingItem.setCoche(false);
        }
        if (packingItem.getTrip() != null && packingItem.getTrip().getId() != null) {
            Trip trip = tripRepository.findById(packingItem.getTrip().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Voyage introuvable : " + packingItem.getTrip().getId()));
            packingItem.setTrip(trip);
        }
        return packingItemRepository.save(packingItem);
    }

    @Override
    public PackingItem update(String id, PackingItem packingItem) {
        PackingItem existing = findById(id);
        existing.setObjet(packingItem.getObjet());
        existing.setCategorie(packingItem.getCategorie());
        existing.setRaisonMeteo(packingItem.getRaisonMeteo());
        existing.setCoche(packingItem.getCoche());
        if (packingItem.getTrip() != null && packingItem.getTrip().getId() != null) {
            Trip trip = tripRepository.findById(packingItem.getTrip().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Voyage introuvable : " + packingItem.getTrip().getId()));
            existing.setTrip(trip);
        }
        return packingItemRepository.save(existing);
    }

    @Override
    public PackingItem toggleCoche(String id) {
        PackingItem existing = findById(id);
        existing.setCoche(!Boolean.TRUE.equals(existing.getCoche()));
        return packingItemRepository.save(existing);
    }

    @Override
    public void deleteById(String id) {
        findById(id);
        packingItemRepository.deleteById(id);
    }
}
