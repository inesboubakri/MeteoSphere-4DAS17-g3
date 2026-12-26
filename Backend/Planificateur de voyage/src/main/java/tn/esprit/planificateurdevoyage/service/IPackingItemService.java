package tn.esprit.planificateurdevoyage.service;

import java.util.List;
import tn.esprit.planificateurdevoyage.domain.PackingItem;

public interface IPackingItemService {
    List<PackingItem> findAll();
    List<PackingItem> findByTripId(String tripId);
    PackingItem findById(String id);
    PackingItem create(PackingItem packingItem);
    PackingItem update(String id, PackingItem packingItem);
    PackingItem toggleCoche(String id);
    void deleteById(String id);
}
