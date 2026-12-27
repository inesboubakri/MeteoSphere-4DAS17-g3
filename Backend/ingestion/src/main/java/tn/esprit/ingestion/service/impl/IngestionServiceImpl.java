package tn.esprit.ingestion.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import tn.esprit.ingestion.config.RabbitMQConfig;
import tn.esprit.ingestion.domain.*;
import tn.esprit.ingestion.exception.*;
import tn.esprit.ingestion.repository.*;
import tn.esprit.ingestion.service.IngestionService;
import tn.esprit.ingestion.web.mapper.IngestionMapper;
import tn.esprit.ingestion.web.dto.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import tn.esprit.ingestion.client.WeatherProviderClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class IngestionServiceImpl implements IngestionService {
    private final ProviderRepository providerRepository;
    private final MonitoredZoneRepository zoneRepository;
    private final IngestionJobRepository jobRepository;
    private final RawObservationRepository observationRepository;
    private final IngestionErrorRepository errorRepository;
    private final IngestionMapper mapper;
    private final List<WeatherProviderClient> weatherProviderClients;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;
    private final MeasurementEventMapper measurementEventMapper;

    @Override public List<Provider> providers() { return providerRepository.findAll(); }
    @Override public Provider createProvider(ProviderRequestDTO dto) { return providerRepository.save(mapper.toProvider(dto)); }
    @Override public Provider updateProvider(String id, ProviderRequestDTO dto) {
        Provider p = providerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fournisseur introuvable : " + id));
        mapper.updateProvider(p, dto); return providerRepository.save(p);
    }
    @Override public void deleteProvider(String id) {
        Provider p = providerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Fournisseur introuvable : " + id));
        jobRepository.findByIdProviderOrderByDateDebutDesc(id).forEach(j -> deleteJob(j.getIdJob()));
        providerRepository.delete(p);
    }

    @Override public List<MonitoredZone> zones() { return zoneRepository.findAll(); }
    @Override public MonitoredZone zone(String id) {
        return zoneRepository.findById(id.replaceFirst("-.*", ""))
                .orElseThrow(() -> new ResourceNotFoundException("Zone introuvable : " + id));
    }
    @Override public MonitoredZone createZone(MonitoredZoneRequestDTO dto) {
        if (dto.idZone() == null) throw new BadRequestException("Le code de la zone est obligatoire.");
        if (zoneRepository.existsById(dto.idZone())) throw new BadRequestException("La zone " + dto.idZone() + " existe déjà.");
        return zoneRepository.save(mapper.toZone(dto));
    }
    @Override public MonitoredZone updateZone(String id, MonitoredZoneRequestDTO dto) {
        MonitoredZone z = zoneRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Zone introuvable : " + id));
        mapper.updateZone(z, dto); return zoneRepository.save(z);
    }
    @Override public void deleteZone(String id) {
        MonitoredZone z = zoneRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Zone introuvable : " + id));
        observationRepository.deleteByZoneId(id); zoneRepository.delete(z);
    }

    @Override public List<RawObservation> observations(String zoneId, String jobId) {
        if (zoneId != null && !zoneId.isBlank()) return observationRepository.findByZoneIdOrderByDateReceptionDesc(zoneId);
        if (jobId != null && !jobId.isBlank()) return observationRepository.findByIdJobOrderByDateReceptionDesc(jobId);
        return observationRepository.findTop500ByOrderByDateReceptionDesc();
    }
    @Override public List<RawObservation> latestObservations() { return observationRepository.findTop100ByOrderByDateReceptionDesc(); }
    @Override public RawObservation updateObservation(String id, String payload) {
        RawObservation o = observationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Observation introuvable : " + id));
        try {
            o.setTemperature(measurementEventMapper.temperature(payload));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Le payload doit être un JSON valide.");
        }
        o.setPayload(payload); return observationRepository.save(o);
    }
    @Override public void deleteObservation(String id) {
        RawObservation o = observationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Observation introuvable : " + id));
        observationRepository.delete(o);
    }

    @Override public List<IngestionJob> jobs() { return jobRepository.findAll(Sort.by(Sort.Direction.DESC, "dateDebut")); }
    @Override public IngestionJob job(String id) { return jobRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Collecte introuvable : " + id)); }

    @Override public IngestionJob launch(String providerId) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new ResourceNotFoundException("Fournisseur introuvable : " + providerId));
        if (!provider.isActif()) throw new BadRequestException("Ce fournisseur est désactivé.");
        List<MonitoredZone> activeZones = zoneRepository.findByActifTrue();
        IngestionJob job = jobRepository.save(IngestionJob.builder()
                .idProvider(providerId).dateDebut(Instant.now()).statut(StatutJob.EN_COURS).nbObservations(0).build());

        int success = 0;
        Set<String> erreurs = new HashSet<>(); // la même panne dans 25 zones ne compte qu'une fois
        for (MonitoredZone zone : activeZones) {
            try {
                String payload = collect(provider, zone);
                Double temperature = measurementEventMapper.temperature(payload);
                RawObservation observation = observationRepository.save(RawObservation.builder()
                        .idJob(job.getIdJob()).zoneId(zone.getIdZone()).payload(payload)
                        .temperature(temperature).dateReception(Instant.now()).build());
                success++;
                publishObservation(observation, provider);
            } catch (RestClientResponseException ex) {
                saveError(job, ex.getStatusCode().value(), "Erreur HTTP fournisseur : " + ex.getStatusText(), erreurs);
            } catch (ResourceAccessException ex) {
                log.warn("{} injoignable : {}", provider.getNom(), ex.getMessage());
                saveError(job, 0, provider.getNom() + " est injoignable.", erreurs);
                break; // inutile d'attendre la même panne pour chaque zone
            } catch (Exception ex) {
                log.warn("Échec collecte fournisseur={} zone={}: {}", providerId, zone.getIdZone(), ex.getMessage());
                saveError(job, 0, ex.getMessage() == null ? "Erreur inconnue pendant la collecte." : ex.getMessage(), erreurs);
            }
        }
        job.setDateFin(Instant.now());
        job.setNbObservations(success);
        job.setStatut(success > 0 || activeZones.isEmpty() ? StatutJob.SUCCES : StatutJob.ECHEC);
        return jobRepository.save(job);
    }


    // ponytail: verrou local, suffisant avec une seule instance d'Ingestion ; un verrou en base s'il y en a plusieurs
    @Override public synchronized void collectSources(Duration age) {
        for (Provider provider : providerRepository.findByActifTrue()) {
            Duration limite = age != null ? age : Duration.ofSeconds(provider.getFrequenceSecondes());
            boolean recente = jobRepository.findTopByIdProviderOrderByDateDebutDesc(provider.getIdProvider())
                    .filter(j -> j.getDateDebut().isAfter(Instant.now().minus(limite))).isPresent();
            if (recente) continue;
            try {
                launch(provider.getIdProvider());
            } catch (RuntimeException ex) {
                log.error("Collecte impossible pour {} : {}", provider.getNom(), ex.getMessage());
            }
        }
    }

    private String collect(Provider provider, MonitoredZone zone) {

        if (provider.getTypeApi() == null ||
                provider.getTypeApi().isBlank()) {
            throw new IllegalArgumentException(
                    "Le type API du fournisseur n'est pas renseigné."
            );
        }

        WeatherProviderClient client = weatherProviderClients.stream()
                .filter(c -> c.getTypeApi().equalsIgnoreCase(
                        provider.getTypeApi().trim()
                ))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Aucun connecteur disponible pour le type : "
                                + provider.getTypeApi()
                ));

        return client.collect(provider, zone);
    }


    private void saveError(IngestionJob job, Integer code, String message, Set<String> dejaVues) {
        if (!dejaVues.add(message)) return;
        errorRepository.save(IngestionError.builder().idJob(job.getIdJob()).message(message)
                .codeHttp(code).dateErreur(Instant.now()).traite(false).build());
    }
    /** Une mesure par message. RabbitMQ arrêté ne doit pas faire échouer la collecte. */
    private void publishObservation(RawObservation observation, Provider provider) {
        try {
            for (MeasurementEventDTO event : measurementEventMapper.toEvents(observation, provider)) {
                rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.MEASUREMENTS_ROUTING_KEY,
                        objectMapper.writeValueAsString(event));
            }
            log.info("Mesures publiées pour la zone {}", observation.getZoneId());
        } catch (AmqpException | JsonProcessingException ex) {
            log.warn("measurement.received non publié : {}", ex.getMessage());
        }
    }

    @Override public void deleteJob(String id) {
        job(id);
        observationRepository.deleteByIdJob(id); errorRepository.deleteByIdJob(id); jobRepository.deleteById(id);
    }
    @Override public List<IngestionError> errors(String jobId, Boolean traite) {
        if (jobId != null && !jobId.isBlank()) return errorRepository.findByIdJobOrderByDateErreurDesc(jobId);
        if (Boolean.FALSE.equals(traite)) return errorRepository.findByTraiteFalseOrderByDateErreurDesc();
        return errorRepository.findAll();
    }
    @Override public IngestionError markErrorProcessed(String id, boolean traite) {
        IngestionError e = errorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Erreur introuvable : " + id));
        e.setTraite(traite); return errorRepository.save(e);
    }
    @Override public void deleteError(String id) {
        IngestionError e = errorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Erreur introuvable : " + id));
        errorRepository.delete(e);
    }
}
