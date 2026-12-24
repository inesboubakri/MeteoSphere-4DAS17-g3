package tn.esprit.air_et_sante.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;
import tn.esprit.air_et_sante.feignClient.OpenMeteoClient;
import tn.esprit.air_et_sante.producer.AirQualityProducer;
import tn.esprit.air_et_sante.repository.IAirReadingRepository;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.service.IAirReadingService;
import tn.esprit.air_et_sante.service.factory.IndiceStrategyFactory;
import tn.esprit.air_et_sante.service.observer.AirReadingSubject;
import tn.esprit.air_et_sante.web.dto.AirReadingRequestDTO;
import tn.esprit.air_et_sante.web.dto.AirReadingResponseDTO;
import tn.esprit.air_et_sante.web.dto.OpenMeteoResponse;
import tn.esprit.air_et_sante.web.dto.PollutionMoyenneZoneDTO;
import tn.esprit.air_et_sante.web.dto.TopZonePollueeDTO;
import tn.esprit.air_et_sante.web.mapper.AirReadingMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class AirReadingServiceImpl implements IAirReadingService {

    private final IAirReadingRepository airReadingRepository;
    private final IAirZoneRepository airZoneRepository;
    private final IPollutantRepository pollutantRepository;
    private final AirReadingMapper airReadingMapper;
    private final IndiceStrategyFactory indiceStrategyFactory;
    private final AirReadingSubject airReadingSubject;
    private final AirQualityProducer airQualityProducer;
    private final OpenMeteoClient openMeteoClient;

    @Override
    public AirReadingResponseDTO creer(AirReadingRequestDTO dto) {
        AirReading airReading = airReadingMapper.toEntity(dto);
        airReading.setAirZone(resoudreZone(dto.getZoneId()));
        airReading.setPollutant(resoudrePolluant(dto.getPollutantId()));
        airReading.setIndice(resoudreIndice(dto, airReading));

        // Relevé le plus récent avant l'enregistrement : sert à détecter un changement
        Optional<AirReading> precedent = airReadingRepository
                .findFirstByAirZone_IdZoneAndPollutant_IdPollutantOrderByDateMesureDesc(
                        dto.getZoneId(), dto.getPollutantId());

        AirReading saved = airReadingRepository.save(airReading);
        notifierChangement(precedent, saved);

        // Construction d'un message simple puis publication asynchrone dans RabbitMQ
        String message = "Qualité de l'air : " + saved.getAirZone().getNom() + " - "
                + saved.getPollutant().getSymbole() + " = " + saved.getConcentration()
                + " (" + saved.getIndice() + ")";
        airQualityProducer.envoyerNotification(message);

        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AirReadingResponseDTO findById(Long id) {
        return toResponse(getAirReading(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AirReadingResponseDTO> findAll() {
        return airReadingRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public AirReadingResponseDTO update(Long id, AirReadingRequestDTO dto) {
        AirReading existant = getAirReading(id);
        existant.setConcentration(dto.getConcentration());
        existant.setDateMesure(dto.getDateMesure());
        existant.setSource(dto.getSource());
        existant.setAirZone(resoudreZone(dto.getZoneId()));
        existant.setPollutant(resoudrePolluant(dto.getPollutantId()));
        existant.setIndice(resoudreIndice(dto, existant));
        return toResponse(airReadingRepository.save(existant));
    }

    @Override
    public void deleteById(Long id) {
        if (!airReadingRepository.existsById(id)) {
            throw new ResourceNotFoundException("AirReading", id);
        }
        airReadingRepository.deleteById(id);
    }

    /** Lit l'API externe Open-Meteo et enregistre un relevé (source API) par polluant connu. */
    @Override
    public List<AirReadingResponseDTO> importerOpenMeteo(Long zoneId) {
        AirZone zone = resoudreZone(zoneId);
        OpenMeteoResponse.Current mesures = openMeteoClient.getAirQuality(zone.getLatitude(), zone.getLongitude(),
                "pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone", "auto").current();

        List<AirReadingResponseDTO> releves = new ArrayList<>();
        for (Pollutant pollutant : pollutantRepository.findAll()) {
            Double concentration = concentration(mesures, pollutant.getSymbole());
            if (concentration != null) {
                releves.add(creer(AirReadingRequestDTO.builder()
                        .zoneId(zoneId).pollutantId(pollutant.getIdPollutant())
                        .concentration(concentration).dateMesure(mesures.time())
                        .source(SourceReleve.API).build()));
            }
        }
        return releves;
    }

    private Double concentration(OpenMeteoResponse.Current mesures, String symbole) {
        return switch (symbole) {
            case "PM10" -> mesures.pm10();
            case "PM2.5" -> mesures.pm2_5();
            case "CO" -> mesures.carbon_monoxide();
            case "NO2" -> mesures.nitrogen_dioxide();
            case "SO2" -> mesures.sulphur_dioxide();
            case "O3" -> mesures.ozone();
            default -> null; // polluant non fourni par Open-Meteo
        };
    }

    // ========================================================================

    /**
     * Prévient les observateurs (pattern Observer) seulement quand la situation change :
     * passage au-dessus du seuil, ou retour en dessous. Un relevé plus ancien que le
     * dernier connu ne décrit pas la situation actuelle : il ne déclenche rien.
     */
    private void notifierChangement(Optional<AirReading> precedent, AirReading nouveau) {
        if (precedent.isPresent() && precedent.get().getDateMesure().isAfter(nouveau.getDateMesure())) {
            return;
        }
        boolean depassaitAvant = precedent.map(this::depasseSeuil).orElse(false);
        boolean depasseMaintenant = depasseSeuil(nouveau);
        if (depasseMaintenant && !depassaitAvant) {
            airReadingSubject.notifierSeuilDepasse(nouveau);
        } else if (!depasseMaintenant && depassaitAvant) {
            airReadingSubject.notifierRetourNormale(nouveau);
        }
    }

    private boolean depasseSeuil(AirReading airReading) {
        Double seuil = airReading.getPollutant().getSeuilAlerte();
        return seuil != null && airReading.getConcentration() != null
                && airReading.getConcentration() > seuil;
    }

    /**
     * Convertit l'entité en DTO de réponse ; seuilDepasse (ignoré par le mapper) est calculé.
     */
    private AirReadingResponseDTO toResponse(AirReading airReading) {
        AirReadingResponseDTO dto = airReadingMapper.toDto(airReading);
        dto.setSeuilDepasse(airReading.getPollutant() != null && depasseSeuil(airReading));
        return dto;
    }

    /** Indice fourni par l'utilisateur (correction manuelle), sinon calculé avec le seuil complet. */
    private IndiceQualiteAir resoudreIndice(AirReadingRequestDTO dto, AirReading airReading) {
        if (dto.getIndice() != null) {
            return dto.getIndice();
        }
        return indiceStrategyFactory.resoudre(ProfilSante.ADULTE_SAIN)
                .calculerIndice(airReading.getPollutant(), airReading);
    }

    private AirReading getAirReading(Long id) {
        return airReadingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AirReading", id));
    }

    private AirZone resoudreZone(Long zoneId) {
        if (zoneId == null) {
            throw new IllegalArgumentException("La zone du relevé est obligatoire");
        }
        return airZoneRepository.findById(zoneId)
                .orElseThrow(() -> new ResourceNotFoundException("AirZone", zoneId));
    }

    private Pollutant resoudrePolluant(Long pollutantId) {
        if (pollutantId == null) {
            throw new IllegalArgumentException("Le polluant du relevé est obligatoire");
        }
        return pollutantRepository.findById(pollutantId)
                .orElseThrow(() -> new ResourceNotFoundException("Pollutant", pollutantId));
    }

    // ===================== Query Methods =====================

    @Override
    @Transactional(readOnly = true)
    public List<AirReadingResponseDTO> findByZone(Long zoneId) {
        return airReadingRepository.findByAirZone_IdZoneOrderByDateMesureDesc(zoneId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AirReadingResponseDTO> findByIndice(IndiceQualiteAir indice, Pageable pageable) {
        return airReadingRepository.findByIndice(indice, pageable)
                .map(this::toResponse);
    }

    // ===================== JPQL =====================

    @Override
    @Transactional(readOnly = true)
    public List<AirReadingResponseDTO> rechercherReleves(Long zoneId, Long pollutantId,
                                                         LocalDateTime dateDebut, LocalDateTime dateFin) {
        return airReadingRepository.rechercherReleves(zoneId, pollutantId, dateDebut, dateFin).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AirReadingResponseDTO> derniersReleves(Long zoneId) {
        return airReadingRepository.derniersReleves(zoneId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PollutionMoyenneZoneDTO> pollutionMoyenneParZone() {
        return airReadingRepository.pollutionMoyenneParZone();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopZonePollueeDTO> topZonesPolluees(Pageable pageable) {
        return airReadingRepository.topZonesPolluees(pageable);
    }
}
