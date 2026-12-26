package tn.esprit.air_et_sante.service.impl;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.config.UtilisateurCourant;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.Alerte;
import tn.esprit.air_et_sante.domain.AlerteAbonnement;
import tn.esprit.air_et_sante.domain.SensitivityCache;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.StatutAlerte;
import tn.esprit.air_et_sante.domain.enums.TypeAlerte;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.IAirReadingRepository;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IAlerteAbonnementRepository;
import tn.esprit.air_et_sante.repository.IAlerteRepository;
import tn.esprit.air_et_sante.repository.ISensitivityCacheRepository;
import tn.esprit.air_et_sante.service.IAlerteService;
import tn.esprit.air_et_sante.service.IHealthAdviceService;
import tn.esprit.air_et_sante.service.observer.AlerteCreee;
import tn.esprit.air_et_sante.service.observer.RelevesModifies;
import tn.esprit.air_et_sante.service.strategy.CalculNiveauAir;
import tn.esprit.air_et_sante.service.strategy.NiveauAir;
import tn.esprit.air_et_sante.web.dto.AbonnementDTO;
import tn.esprit.air_et_sante.web.dto.AlerteHistoriqueDTO;
import tn.esprit.air_et_sante.web.dto.NotificationDTO;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AlerteServiceImpl implements IAlerteService {

    private static final long VERROU_ALERTES = 8088L;
    private static final int TENTATIVES_MAX = 3;
    private static final Duration PAUSE_ENTRE_ESSAIS = Duration.ofMinutes(4);

    private final IAlerteAbonnementRepository abonnementRepository;
    private final IAlerteRepository alerteRepository;
    private final IAirZoneRepository airZoneRepository;
    private final IAirReadingRepository airReadingRepository;
    private final ISensitivityCacheRepository sensitivityCacheRepository;
    private final IHealthAdviceService healthAdviceService;
    private final CalculNiveauAir calculNiveauAir;
    private final EmailService emailService;
    private final UtilisateurCourant utilisateurCourant;
    private final ApplicationEventPublisher evenements;

    // ===================== Détection =====================

    @Override
    public void verifier() {
        airReadingRepository.attendreVerrou(VERROU_ALERTES); // une seule instance à la fois
        List<AlerteAbonnement> abonnements = abonnementRepository.tousAvecZone();
        if (abonnements.isEmpty()) {
            return;
        }
        Map<Long, List<AirReading>> parZone = airReadingRepository.derniersRelevesToutesZones().stream()
                .collect(Collectors.groupingBy(r -> r.getAirZone().getIdZone()));
        for (AlerteAbonnement abonnement : abonnements) {
            Optional<SensitivityCache> personne = sensitivityCacheRepository.findByUserId(abonnement.getUserId());
            ProfilSante profil = personne.map(SensitivityCache::getProfil).orElse(ProfilSante.ADULTE_SAIN);
            ProfilSante profilDeCalcul = personne.map(SensitivityCache::profilDeCalcul).orElse(ProfilSante.ADULTE_SAIN);
            calculNiveauAir.calculer(parZone.getOrDefault(abonnement.getZone().getIdZone(), List.of()), profilDeCalcul)
                    // Une mesure ancienne ne décrit pas l'air actuel : elle ne déclenche rien
                    .filter(n -> !CalculNiveauAir.estAncienne(n.pire().getDateMesure()))
                    .ifPresent(n -> comparer(abonnement, n, profil));
        }
    }

    /** Un message quand l'air devient mauvais, un autre quand il redevient correct, rien entre les deux. */
    private void comparer(AlerteAbonnement abonnement, NiveauAir niveau, ProfilSante profil) {
        boolean mauvais = niveau.niveau().compareTo(IndiceQualiteAir.MAUVAIS) >= 0;
        if (mauvais == abonnement.isEnAlerte()) {
            return;
        }
        abonnement.setEnAlerte(mauvais);
        AirReading pire = niveau.pire();
        Alerte alerte = new Alerte();
        alerte.setUserId(abonnement.getUserId());
        alerte.setEmail(abonnement.getEmail());
        alerte.setZoneId(abonnement.getZone().getIdZone());
        alerte.setNomZone(abonnement.getZone().getNom());
        alerte.setType(mauvais ? TypeAlerte.DEBUT : TypeAlerte.FIN);
        alerte.setNiveau(niveau.niveau());
        alerte.setPolluant(pire.getPollutant().getSymbole());
        alerte.setConcentration(pire.getConcentration());
        alerte.setUnite(pire.getPollutant().getUnite());
        alerte.setDateMesure(pire.getDateMesure());
        alerte.setConseil(healthAdviceService.conseilGeneral(niveau.niveau(), profil));
        alerte.setStatut(StatutAlerte.EN_ATTENTE);
        alerte.setDateCreation(maintenant());
        evenements.publishEvent(new AlerteCreee(alerteRepository.save(alerte).getIdAlerte()));
    }

    // ===================== Envoi =====================

    @Override
    public void envoyer(Long alerteId) {
        Alerte alerte = alerteRepository.reserver(alerteId).orElse(null);
        if (alerte == null || alerte.getStatut() != StatutAlerte.EN_ATTENTE || essayeeRecemment(alerte)) {
            return;
        }
        Optional<AlerteAbonnement> abonnement =
                abonnementRepository.findByUserIdAndZone_IdZone(alerte.getUserId(), alerte.getZoneId());
        if (abonnement.isEmpty()) {
            alerte.setStatut(StatutAlerte.ANNULE); // désabonné entre-temps
            return;
        }
        alerte.setTentatives(alerte.getTentatives() + 1);
        alerte.setDernierEssai(maintenant());
        try {
            emailService.envoyer(alerte, abonnement.get().getJeton());
            alerte.setStatut(StatutAlerte.ENVOYE);
            alerte.setErreur(null);
        } catch (RuntimeException e) {
            log.warn("Alerte {} non envoyee (essai {}) : {}", alerteId, alerte.getTentatives(), e.getMessage());
            alerte.setErreur(couper(e.getMessage()));
            if (alerte.getTentatives() >= TENTATIVES_MAX) {
                alerte.setStatut(StatutAlerte.ECHEC);
            }
        }
    }

    private boolean essayeeRecemment(Alerte alerte) {
        return alerte.getDernierEssai() != null
                && alerte.getDernierEssai().isAfter(maintenant().minus(PAUSE_ENTRE_ESSAIS));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> enAttente() {
        return alerteRepository.findByStatut(StatutAlerte.EN_ATTENTE).stream()
                .filter(a -> !essayeeRecemment(a)).map(Alerte::getIdAlerte).toList();
    }

    @Override
    public void renvoyer(Long alerteId) {
        Alerte alerte = alerteRepository.reserver(alerteId)
                .orElseThrow(() -> new ResourceNotFoundException("Alerte", alerteId));
        if (alerte.getStatut() != StatutAlerte.ECHEC) {
            throw new IllegalArgumentException("Seule une alerte en échec peut être renvoyée");
        }
        alerte.setStatut(StatutAlerte.EN_ATTENTE);
        alerte.setTentatives(0);
        alerte.setErreur(null);
        alerte.setDernierEssai(null);
        evenements.publishEvent(new AlerteCreee(alerteId));
    }

    // ===================== Abonnements =====================

    @Override
    public AbonnementDTO abonner(Long zoneId) {
        Long userId = utilisateurCourant.idObligatoire();
        String email = utilisateurCourant.email().orElseThrow(
                () -> new IllegalArgumentException("Ajoutez une adresse email à votre compte pour recevoir des alertes"));
        AirZone zone = airZoneRepository.findById(zoneId).filter(utilisateurCourant::peutVoir)
                .orElseThrow(() -> new ResourceNotFoundException("AirZone", zoneId));
        AlerteAbonnement abonnement = abonnementRepository.findByUserIdAndZone_IdZone(userId, zoneId).orElseGet(() -> {
            AlerteAbonnement nouveau = new AlerteAbonnement();
            nouveau.setUserId(userId);
            nouveau.setZone(zone);
            nouveau.setJeton(UUID.randomUUID().toString());
            return nouveau;
        });
        abonnement.setEmail(email);
        abonnementRepository.save(abonnement);
        evenements.publishEvent(new RelevesModifies()); // si l'air est déjà mauvais, prévenir tout de suite
        return toDto(abonnement);
    }

    @Override
    public void desabonner(Long zoneId) {
        abonnementRepository.findByUserIdAndZone_IdZone(utilisateurCourant.idObligatoire(), zoneId)
                .ifPresent(abonnementRepository::delete);
    }

    @Override
    public void desabonnerParJeton(String jeton) {
        abonnementRepository.findByJeton(jeton).ifPresent(abonnementRepository::delete);
    }

    /** L'adresse est remise à jour si l'utilisateur l'a changée dans son compte. */
    @Override
    public List<AbonnementDTO> mesAbonnements() {
        List<AlerteAbonnement> abonnements = abonnementRepository.deLUtilisateur(utilisateurCourant.idObligatoire());
        utilisateurCourant.email().ifPresent(email -> abonnements.forEach(a -> a.setEmail(email)));
        return abonnements.stream().map(this::toDto).toList();
    }

    // ===================== Lecture =====================

    @Override
    @Transactional(readOnly = true)
    public List<NotificationDTO> mesNotifications() {
        return alerteRepository.findTop20ByUserIdOrderByDateCreationDesc(utilisateurCourant.idObligatoire()).stream()
                .map(a -> new NotificationDTO(a.getIdAlerte(), a.getZoneId(), a.getNomZone(), a.getType(),
                        a.getNiveau(), a.getPolluant(), a.getDateCreation(), a.isLue()))
                .toList();
    }

    @Override
    public void marquerLues() {
        alerteRepository.marquerLues(utilisateurCourant.idObligatoire());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlerteHistoriqueDTO> historique() {
        return alerteRepository.findTop200ByOrderByDateCreationDesc().stream()
                .map(a -> new AlerteHistoriqueDTO(a.getIdAlerte(), cacher(a.getEmail()), a.getNomZone(), a.getType(),
                        a.getStatut(), a.getTentatives(), a.getErreur(), a.getDateCreation()))
                .toList();
    }

    private AbonnementDTO toDto(AlerteAbonnement a) {
        return new AbonnementDTO(a.getZone().getIdZone(), a.getZone().getNom(), a.getEmail(), a.isEnAlerte());
    }

    /** exemple@mail.com devient e***@mail.com. */
    private static String cacher(String email) {
        return email.replaceAll("(?<=^.)[^@]*", "***");
    }

    private static String couper(String texte) {
        return texte == null ? "Erreur inconnue" : texte.substring(0, Math.min(250, texte.length()));
    }

    private static LocalDateTime maintenant() {
        return LocalDateTime.now(ZoneId.systemDefault());
    }
}
