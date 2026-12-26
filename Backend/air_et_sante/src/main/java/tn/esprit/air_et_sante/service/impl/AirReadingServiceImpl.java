package tn.esprit.air_et_sante.service.impl;

import tn.esprit.air_et_sante.service.strategy.IIndiceStrategy;
import java.util.function.Predicate;
import tn.esprit.air_et_sante.service.observer.RelevesModifies;
import tn.esprit.air_et_sante.service.strategy.CalculNiveauAir;
import tn.esprit.air_et_sante.web.dto.ChangementQualiteEvent;
import org.springframework.context.ApplicationEventPublisher;
import tn.esprit.air_et_sante.config.UtilisateurCourant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import tn.esprit.air_et_sante.web.dto.ZoneQualiteDTO;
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
import tn.esprit.air_et_sante.web.dto.SyntheseZoneDTO;
import tn.esprit.air_et_sante.web.dto.TopZonePollueeDTO;
import tn.esprit.air_et_sante.web.mapper.AirReadingMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class AirReadingServiceImpl implements IAirReadingService {

    private static final String MESURES = "pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone";
    private static final int ZONES_PAR_APPEL = 50;
    private static final long VERROU_IMPORT = 8086L;

    private final IAirReadingRepository airReadingRepository;
    private final IAirZoneRepository airZoneRepository;
    private final IPollutantRepository pollutantRepository;
    private final AirReadingMapper airReadingMapper;
    private final IndiceStrategyFactory indiceStrategyFactory;
    private final AirReadingSubject airReadingSubject;
    private final AirQualityProducer airQualityProducer;
    private final OpenMeteoClient openMeteoClient;
    private final UtilisateurCourant utilisateurCourant;
    private final ApplicationEventPublisher evenements;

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
        publierChangement(precedent, saved);
        evenements.publishEvent(new RelevesModifies());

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
        evenements.publishEvent(new RelevesModifies());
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
        return importer(List.of(resoudreZone(zoneId))).stream().map(this::toResponse).toList();
    }

    /** Mise à jour horaire. */
    @Override
    public int importerToutesLesZones() {
        List<AirZone> zones = airZoneRepository.findAll();
        int total = 0;
        for (int debut = 0; debut < zones.size(); debut += ZONES_PAR_APPEL) {
            total += importer(zones.subList(debut, Math.min(debut + ZONES_PAR_APPEL, zones.size()))).size();
        }
        return total;
    }

    /** Ajoute les mesures d'Open-Meteo qui ne sont pas encore en base (le verrou évite les doublons entre instances). */
    private List<AirReading> importer(List<AirZone> zones) {
        airReadingRepository.attendreVerrou(VERROU_IMPORT);
        List<OpenMeteoResponse> reponses = lireOpenMeteo(zones);
        List<Pollutant> pollutants = pollutantRepository.findAll();
        Optional<LocalDateTime> plusAncienne = reponses.stream().map(r -> r.current().time()).min(Comparator.naturalOrder());
        if (plusAncienne.isEmpty()) {
            return List.of();
        }
        Set<String> dejaImportes = airReadingRepository
                .findBySourceAndDateMesureGreaterThanEqual(SourceReleve.API, plusAncienne.get()).stream()
                .map(r -> cle(r.getAirZone(), r.getPollutant()) + r.getDateMesure())
                .collect(Collectors.toSet());
        Map<String, AirReading> precedents = airReadingRepository.derniersRelevesToutesZones().stream()
                .collect(Collectors.toMap(r -> cle(r.getAirZone(), r.getPollutant()), Function.identity()));

        List<AirReading> nouveaux = new ArrayList<>();
        for (int i = 0; i < zones.size(); i++) {
            AirZone zone = zones.get(i);
            OpenMeteoResponse.Current mesures = reponses.get(i).current();
            for (Pollutant pollutant : pollutants) {
                Double concentration = concentration(mesures, pollutant.getSymbole());
                String cle = cle(zone, pollutant);
                if (concentration == null || dejaImportes.contains(cle + mesures.time())) {
                    continue;
                }
                AirReading releve = AirReading.builder().airZone(zone).pollutant(pollutant)
                        .concentration(concentration).dateMesure(mesures.time()).source(SourceReleve.API).build();
                releve.setIndice(calculerIndice(releve));
                nouveaux.add(airReadingRepository.save(releve));

                Optional<AirReading> precedent = Optional.ofNullable(precedents.get(cle));
                notifierChangement(precedent, releve);
                publierChangement(precedent, releve);
            }
        }
        evenements.publishEvent(new RelevesModifies());
        return nouveaux;
    }

    private List<OpenMeteoResponse> lireOpenMeteo(List<AirZone> zones) {
        // Même fuseau pour toutes les zones : les dates restent comparables entre elles
        String fuseau = ZoneId.systemDefault().getId();
        if (zones.size() == 1) {
            // Pour un seul lieu, Open-Meteo renvoie un objet et non une liste
            return List.of(openMeteoClient.getAirQuality(zones.get(0).getLatitude(), zones.get(0).getLongitude(),
                    MESURES, fuseau));
        }
        return zones.isEmpty() ? List.of() : openMeteoClient.getAirQualities(
                zones.stream().map(z -> String.valueOf(z.getLatitude())).collect(Collectors.joining(",")),
                zones.stream().map(z -> String.valueOf(z.getLongitude())).collect(Collectors.joining(",")),
                MESURES, fuseau);
    }

    private String cle(AirZone zone, Pollutant pollutant) {
        return zone.getIdZone() + "-" + pollutant.getIdPollutant() + "-";
    }

    /** Message asynchrone dans RabbitMQ, seulement si le niveau du polluant a changé. */
    private void publierChangement(Optional<AirReading> precedent, AirReading releve) {
        precedent.filter(p -> !p.getDateMesure().isAfter(releve.getDateMesure()) && p.getIndice() != releve.getIndice())
                .ifPresent(p -> airQualityProducer.publier(new ChangementQualiteEvent(releve.getAirZone().getIdZone(),
                        releve.getAirZone().getNom(), releve.getPollutant().getSymbole(), releve.getConcentration(),
                        releve.getPollutant().getUnite(), p.getIndice(), releve.getIndice(), releve.getDateMesure())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AirReading> mesurer(double latitude, double longitude) {
        AirZone lieu = new AirZone();
        lieu.setLatitude(latitude);
        lieu.setLongitude(longitude);
        OpenMeteoResponse.Current mesures = lireOpenMeteo(List.of(lieu)).get(0).current();
        List<AirReading> releves = new ArrayList<>();
        for (Pollutant pollutant : pollutantRepository.findAll()) {
            Double concentration = concentration(mesures, pollutant.getSymbole());
            if (concentration != null) {
                AirReading releve = AirReading.builder().airZone(lieu).pollutant(pollutant)
                        .concentration(concentration).dateMesure(mesures.time()).source(SourceReleve.API).build();
                releve.setIndice(calculerIndice(releve));
                releves.add(releve);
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
        if (!utilisateurCourant.peutVoir(airReading.getAirZone())) {
            dto.setZoneNom("Zone privée");
        }
        dto.setSeuilDepasse(airReading.getPollutant() != null && depasseSeuil(airReading));
        return dto;
    }

    /** Indice fourni par l'utilisateur (correction manuelle), sinon calculé avec le seuil complet. */
    private IndiceQualiteAir resoudreIndice(AirReadingRequestDTO dto, AirReading airReading) {
        if (dto.getIndice() != null) {
            return dto.getIndice();
        }
        return calculerIndice(airReading);
    }

    private IndiceQualiteAir calculerIndice(AirReading airReading) {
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

    /** Zones personnelles des autres utilisateurs. */
    private Set<Long> zonesCachees() {
        return airZoneRepository.findAll().stream().filter(z -> !utilisateurCourant.peutVoir(z))
                .map(AirZone::getIdZone).collect(Collectors.toSet());
    }

    private void verifierVisible(Long zoneId) {
        if (airZoneRepository.findById(zoneId).filter(z -> !utilisateurCourant.peutVoir(z)).isPresent()) {
            throw new ResourceNotFoundException("AirZone", zoneId);
        }
    }

    // ===================== Query Methods =====================

    @Override
    @Transactional(readOnly = true)
    public List<AirReadingResponseDTO> findByZone(Long zoneId) {
        verifierVisible(zoneId);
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
        verifierVisible(zoneId);
        return airReadingRepository.rechercherReleves(zoneId, pollutantId, dateDebut, dateFin).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AirReadingResponseDTO> derniersReleves(Long zoneId) {
        verifierVisible(zoneId);
        return airReadingRepository.derniersReleves(zoneId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PollutionMoyenneZoneDTO> pollutionMoyenneParZone() {
        Set<Long> cachees = zonesCachees();
        return airReadingRepository.pollutionMoyenneParZone().stream()
                .filter(m -> !cachees.contains(m.zoneId())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SyntheseZoneDTO> synthese(int jours) {
        if (jours < 1 || jours > 30) {
            throw new IllegalArgumentException("La période doit être comprise entre 1 et 30 jours");
        }
        Set<Long> cachees = zonesCachees();
        IIndiceStrategy strategie = indiceStrategyFactory.resoudre(ProfilSante.ADULTE_SAIN);
        return airReadingRepository.synthese(LocalDateTime.now(ZoneId.systemDefault()).minusDays(jours)).stream()
                .filter(s -> !cachees.contains(s.zoneId()))
                .map(s -> {
                    Pollutant polluant = new Pollutant();
                    polluant.setSeuilAlerte(s.seuilAlerte());
                    AirReading moyenne = new AirReading();
                    moyenne.setConcentration(s.moyenne());
                    return s.avecIndice(strategie.calculerIndice(polluant, moyenne));
                }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopZonePollueeDTO> topZonesPolluees(Pageable pageable) {
        Set<Long> cachees = zonesCachees();
        return airReadingRepository.topZonesPolluees(pageable).stream()
                .filter(t -> !cachees.contains(t.zoneId())).toList();
    }

    // ===================== Qualité actuelle =====================

    /** L'indice d'une zone est celui de son pire polluant : un seul polluant dangereux suffit. */
    @Override
    @Transactional(readOnly = true)
    public List<ZoneQualiteDTO> qualiteParZone() {
        return qualite(utilisateurCourant::peutVoir);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ZoneQualiteDTO> qualitePublique() {
        return qualite(zone -> zone.getProprietaireId() == null);
    }

    private List<ZoneQualiteDTO> qualite(Predicate<AirZone> filtre) {
        Map<AirZone, List<AirReading>> parZone = airReadingRepository.derniersRelevesToutesZones().stream()
                .filter(r -> r.getIndice() != null && filtre.test(r.getAirZone()))
                .collect(Collectors.groupingBy(AirReading::getAirZone));
        return parZone.entrySet().stream().map(entree -> CalculNiveauAir.recents(entree.getValue()).stream()
                        // Indice enregistré : il tient compte d'une correction faite par l'administrateur
                        .max(Comparator.comparing(AirReading::getIndice).thenComparingDouble(CalculNiveauAir::partDuSeuil))
                        .map(pire -> new ZoneQualiteDTO(entree.getKey().getIdZone(), entree.getKey().getNom(),
                                pire.getIndice(), pire.getPollutant().getSymbole(), pire.getConcentration(),
                                pire.getPollutant().getUnite(), pire.getDateMesure(),
                                CalculNiveauAir.estAncienne(pire.getDateMesure()))))
                .flatMap(Optional::stream).toList();
    }
}
