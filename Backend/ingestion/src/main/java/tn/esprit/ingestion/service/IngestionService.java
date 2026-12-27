package tn.esprit.ingestion.service;

import tn.esprit.ingestion.domain.*;
import tn.esprit.ingestion.web.dto.*;
import java.util.List;

public interface IngestionService {
    List<Provider> providers();
    Provider createProvider(ProviderRequestDTO dto);
    Provider updateProvider(String id, ProviderRequestDTO dto);
    void deleteProvider(String id);
    List<MonitoredZone> zones();
    MonitoredZone createZone(MonitoredZoneRequestDTO dto);
    MonitoredZone updateZone(String id, MonitoredZoneRequestDTO dto);
    void deleteZone(String id);
    List<RawObservation> observations(String zoneId, String jobId);
    List<RawObservation> latestObservations();
    RawObservation updateObservation(String id, String payload);
    void deleteObservation(String id);
    List<IngestionJob> jobs();
    IngestionJob job(String id);
    IngestionJob launch(String providerId);
    void deleteJob(String id);
    List<IngestionError> errors(String jobId, Boolean traite);
    IngestionError markErrorProcessed(String id, boolean traite);
    void deleteError(String id);
}
