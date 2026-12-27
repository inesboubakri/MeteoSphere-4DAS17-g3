
package tn.esprit.ingestion.web.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.ingestion.domain.*;
import tn.esprit.ingestion.web.dto.*;

@Component
public class IngestionMapper {

    // Conversion DTO vers Provider
    public Provider toProvider(ProviderRequestDTO dto) {
        return Provider.builder()
                .nom(dto.nom())
                .urlBase(dto.urlBase())
                .typeApi(dto.typeApi().trim().toUpperCase())
                .frequenceSecondes(dto.frequenceSecondes())
                .actif(dto.actif())
                .build();
    }

    // Mise à jour d'un fournisseur
    public void updateProvider(Provider entity, ProviderRequestDTO dto) {
        entity.setNom(dto.nom());
        entity.setUrlBase(dto.urlBase());
        entity.setTypeApi(dto.typeApi().trim().toUpperCase());
        entity.setFrequenceSecondes(dto.frequenceSecondes());
        entity.setActif(dto.actif());
    }

    // Conversion DTO vers MonitoredZone
    public MonitoredZone toZone(MonitoredZoneRequestDTO dto) {
        return MonitoredZone.builder()
                .idZone(dto.idZone())
                .nom(dto.nom())
                .latitude(dto.latitude())
                .longitude(dto.longitude())
                .actif(dto.actif())
                .build();
    }

    // Mise à jour d'une zone
    public void updateZone(MonitoredZone entity, MonitoredZoneRequestDTO dto) {
        entity.setNom(dto.nom());
        entity.setLatitude(dto.latitude());
        entity.setLongitude(dto.longitude());
        entity.setActif(dto.actif());
    }
}
