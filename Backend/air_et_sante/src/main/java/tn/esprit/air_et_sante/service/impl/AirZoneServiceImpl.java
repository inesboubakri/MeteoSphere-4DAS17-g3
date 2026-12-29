package tn.esprit.air_et_sante.service.impl;

import tn.esprit.air_et_sante.web.dto.VerificationZoneDTO;
import tn.esprit.air_et_sante.service.ILieuService;
import tn.esprit.air_et_sante.exception.ChampInvalideException;
import java.util.LinkedHashMap;
import java.util.Map;
import tn.esprit.air_et_sante.config.UtilisateurCourant;
import tn.esprit.air_et_sante.web.dto.MaZoneDTO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.enums.OrigineZone;
import tn.esprit.air_et_sante.domain.enums.TypeZone;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.service.IAirZoneService;
import tn.esprit.air_et_sante.web.dto.AirZoneDTO;
import tn.esprit.air_et_sante.web.dto.City;
import tn.esprit.air_et_sante.web.dto.Forecast;
import tn.esprit.air_et_sante.web.dto.ZoneVentDTO;
import tn.esprit.air_et_sante.feignClient.PrevisionClient;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import tn.esprit.air_et_sante.web.mapper.AirZoneMapper;

@Service
@RequiredArgsConstructor
@Transactional
public class AirZoneServiceImpl implements IAirZoneService {

    private static final int MES_ZONES_MAX = 10;
    // Environ un kilomètre : Open-Meteo donne la même valeur aux deux endroits
    private static final double MEME_ENDROIT = 0.01;

    private final IAirZoneRepository airZoneRepository;
    private final AirZoneMapper airZoneMapper;
    private final PrevisionClient previsionClient;
    private final VentRecu ventRecu;
    private final VentMesure ventMesure;
    private final UtilisateurCourant utilisateurCourant;
    private final ILieuService lieuService;

    @Override
    public AirZoneDTO creer(AirZoneDTO dto) {
        if (dto.getId() != null) {
            throw new IllegalArgumentException(
                    "Une nouvelle zone ne doit pas avoir d'identifiant");
        }
        controler(null, dto);
        AirZone airZone = airZoneMapper.toEntity(dto);
        airZone.setOrigine(OrigineZone.ADMIN);
        AirZone saved = airZoneRepository.save(airZone);
        return airZoneMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AirZoneDTO findById(Long id) {
        return airZoneMapper.toDto(getAirZone(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AirZoneDTO> findAll() {
        return airZoneRepository.findAll(Sort.by("nom")).stream()
                .filter(utilisateurCourant::peutVoir)
                .map(airZoneMapper::toDto)
                .toList();
    }

    @Override
    public AirZoneDTO update(Long id, AirZoneDTO dto) {
        AirZone existante = getAirZone(id);
        controler(id, dto);
        existante.setNom(dto.getNom().trim());
        existante.setLatitude(dto.getLatitude());
        existante.setLongitude(dto.getLongitude());
        existante.setType(dto.getType());
        // ni l'identifiant, ni les collections (orphanRemoval les supprimerait)
        return airZoneMapper.toDto(airZoneRepository.save(existante));
    }

    @Override
    public void deleteById(Long id) {
        if (!airZoneRepository.existsById(id)) {
            throw new ResourceNotFoundException("AirZone", id);
        }
        // cascade : les sources de pollution et les relevés de la zone sont aussi supprimés
        airZoneRepository.deleteById(id);
    }

    // ===================== Zones personnelles =====================

    @Override
    public AirZoneDTO ajouterAMesZones(MaZoneDTO dto) {
        Long userId = utilisateurCourant.idObligatoire();
        List<AirZone> mesZones = airZoneRepository.findByProprietaireId(userId);
        if (mesZones.size() >= MES_ZONES_MAX) {
            throw new IllegalArgumentException("Vous suivez déjà " + MES_ZONES_MAX + " zones : retirez-en une d'abord");
        }
        if (mesZones.stream().anyMatch(z -> memeEndroit(z, dto.latitude(), dto.longitude()))) {
            throw new IllegalArgumentException("Cet endroit est déjà dans vos zones");
        }
        if (mesZones.stream().anyMatch(z -> Textes.pareils(z.getNom(), dto.nom()))) {
            throw new ChampInvalideException("nom", "Une de vos zones porte déjà ce nom");
        }
        AirZone zone = new AirZone();
        zone.setNom(dto.nom().trim());
        zone.setLatitude(dto.latitude());
        zone.setLongitude(dto.longitude());
        zone.setType(TypeZone.RESIDENTIEL);
        zone.setOrigine(OrigineZone.UTILISATEUR);
        zone.setProprietaireId(userId);
        return airZoneMapper.toDto(airZoneRepository.save(zone));
    }

    @Override
    public void retirerDeMesZones(Long id) {
        Long userId = utilisateurCourant.idObligatoire();
        AirZone zone = airZoneRepository.findById(id).filter(z -> userId.equals(z.getProprietaireId()))
                .orElseThrow(() -> new ResourceNotFoundException("AirZone", id));
        airZoneRepository.delete(zone);
    }

    /** Vent prévu dans la ville la plus proche de la zone, à la date la plus proche de maintenant. */
    @Override
    @Transactional(readOnly = true)
    public ZoneVentDTO findVent(Long id) {
        AirZone zone = getAirZone(id);
        LocalDateTime maintenant = LocalDateTime.now(ZoneId.systemDefault());
        Forecast prevision = previsionClient.findAll().stream()
                .filter(f -> f.vitesseVent() != null && f.datePrevision() != null && f.city() != null
                        && f.city().latitude() != null && f.city().longitude() != null)
                .min(Comparator.comparingDouble((Forecast f) -> distance(zone, f.city()))
                        .thenComparing(f -> Duration.between(maintenant, f.datePrevision()).abs()))
                .orElseGet(() -> ventRecu.lire(zone.getNom()));
        // Un lieu personnel porte un nom libre : il ne correspond pas à une zone mesurée
        return new ZoneVentDTO(zone.getIdZone(), zone.getNom(), prevision,
                zone.getProprietaireId() == null ? ventMesure.lire(zone.getNom()) : null);
    }

    private double distance(AirZone zone, City city) {
        return Math.hypot(zone.getLatitude() - city.latitude(), zone.getLongitude() - city.longitude());
    }

    private AirZone getAirZone(Long id) {
        return airZoneRepository.findById(id).filter(utilisateurCourant::peutVoir)
                .orElseThrow(() -> new ResourceNotFoundException("AirZone", id));
    }

    // ===================== Contrôle de saisie =====================

    private void controler(Long id, AirZoneDTO dto) {
        Map<String, String> erreurs = verifier(id, dto.getNom(), dto.getLatitude(), dto.getLongitude()).erreurs();
        if (!erreurs.isEmpty()) {
            throw new ChampInvalideException(erreurs);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public VerificationZoneDTO verifier(Long id, String nom, double latitude, double longitude) {
        AirZone actuelle = id == null ? null : getAirZone(id);
        boolean memeNom = actuelle != null && Textes.pareils(actuelle.getNom(), nom);
        boolean memePosition = actuelle != null && actuelle.getLatitude() == latitude && actuelle.getLongitude() == longitude;
        // Les zones personnelles des utilisateurs ne bloquent pas l'administrateur
        List<AirZone> autres = airZoneRepository.findAll().stream()
                .filter(z -> z.getProprietaireId() == null && !z.getIdZone().equals(id)).toList();
        Map<String, String> erreurs = new LinkedHashMap<>();
        if (!memeNom && autres.stream().anyMatch(z -> Textes.pareils(z.getNom(), nom))) {
            erreurs.put("nom", "Une zone porte déjà ce nom");
        }
        if (!memePosition) {
            autres.stream().filter(z -> memeEndroit(z, latitude, longitude)).findFirst()
                    .ifPresent(z -> erreurs.put("latitude", "La zone « " + z.getNom() + " » est déjà à cet endroit"));
        }
        if (memeNom && memePosition) {
            return new VerificationZoneDTO(erreurs, null);
        }
        VerificationZoneDTO carte = lieuService.reconnaitre(nom, latitude, longitude);
        carte.erreurs().forEach(erreurs::putIfAbsent);
        return new VerificationZoneDTO(erreurs, carte.lieu());
    }

    private static boolean memeEndroit(AirZone zone, double latitude, double longitude) {
        return Math.abs(zone.getLatitude() - latitude) < MEME_ENDROIT && Math.abs(zone.getLongitude() - longitude) < MEME_ENDROIT;
    }

    // ===================== Query Methods =====================

    @Override
    @Transactional(readOnly = true)
    public List<AirZoneDTO> findByType(TypeZone type) {
        return airZoneRepository.findByType(type).stream()
                .filter(utilisateurCourant::peutVoir)
                .map(airZoneMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AirZoneDTO> findByNomContaining(String nom) {
        return airZoneRepository.findByNomContainingIgnoreCase(nom).stream()
                .filter(utilisateurCourant::peutVoir)
                .map(airZoneMapper::toDto)
                .toList();
    }
}
