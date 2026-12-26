package tn.esprit.air_et_sante;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static tn.esprit.air_et_sante.DonneesTest.*;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.Alerte;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.*;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.*;
import tn.esprit.air_et_sante.service.IAlerteService;
import tn.esprit.air_et_sante.service.impl.EmailService;

/** Alertes : un message au changement, jamais de répétition, reprise après un échec. Aucun vrai email. */
@SpringBootTest
@Transactional
class AlerteServiceTest {

    private static final Long USER = 888_100L;

    @MockitoBean private EmailService emailService;
    @Autowired private IAlerteService alerteService;
    @Autowired private IAlerteRepository alerteRepository;
    @Autowired private IAlerteAbonnementRepository abonnementRepository;
    @Autowired private IAirZoneRepository airZoneRepository;
    @Autowired private IPollutantRepository pollutantRepository;
    @Autowired private IAirReadingRepository airReadingRepository;
    @Autowired private ISensitivityCacheRepository sensitivityCacheRepository;

    private final LocalDateTime maintenant = LocalDateTime.now();
    private AirZone zone;
    private Pollutant polluant;

    @BeforeEach
    void setUp() {
        zone = airZoneRepository.save(zone("Zone alerte", TypeZone.INDUSTRIEL));
        polluant = pollutantRepository.save(polluant("ALR", 100));
        connecter(USER, "test@example.com", "ROLE_user");
    }

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    private void mesurer(double concentration, int minutes) {
        airReadingRepository.save(releve(zone, polluant, concentration, maintenant.plusMinutes(minutes), IndiceQualiteAir.BON));
        alerteService.verifier();
    }

    private List<Alerte> mesAlertes() {
        return alerteRepository.findTop20ByUserIdOrderByDateCreationDesc(USER);
    }

    @Test
    void uneAlerteAuDebut_uneALaFin_rienEntreLesDeux() {
        alerteService.abonner(zone.getIdZone());
        mesurer(20, 0);
        assertEquals(0, mesAlertes().size());
        mesurer(120, 1);
        mesurer(180, 2);
        assertEquals(List.of(TypeAlerte.DEBUT), mesAlertes().stream().map(Alerte::getType).toList());
        mesurer(30, 3);
        mesurer(25, 4);
        assertEquals(1, mesAlertes().stream().filter(a -> a.getType() == TypeAlerte.FIN).count());
        assertEquals(2, mesAlertes().size());
    }

    @Test
    void leProfilDecideDuNiveau() {
        alerteService.abonner(zone.getIdZone());
        mesurer(80, 0); // 80 % du seuil : MOYEN pour un adulte
        assertTrue(mesAlertes().isEmpty());
        sensitivityCacheRepository.save(profil(USER, ProfilSante.ASTHMATIQUE)); // 133 % du seuil sensible
        alerteService.verifier();
        assertEquals(IndiceQualiteAir.MAUVAIS, mesAlertes().get(0).getNiveau());
    }

    @Test
    void mesureAncienne_neDeclencheRien() {
        alerteService.abonner(zone.getIdZone());
        mesurer(300, -60 * 5);
        assertTrue(mesAlertes().isEmpty());
    }

    @Test
    void envoiReussi_uneSeuleFois() {
        alerteService.abonner(zone.getIdZone());
        mesurer(120, 0);
        Long id = mesAlertes().get(0).getIdAlerte();
        alerteService.envoyer(id);
        alerteService.envoyer(id); // message RabbitMQ reçu deux fois
        verify(emailService, times(1)).envoyer(any(), anyString());
        assertEquals(StatutAlerte.ENVOYE, mesAlertes().get(0).getStatut());
    }

    @Test
    void envoiRate_repris_puisEchecApresTroisEssais_etRenvoiPossible() {
        doThrow(new IllegalStateException("Gmail en panne")).when(emailService).envoyer(any(), anyString());
        alerteService.abonner(zone.getIdZone());
        mesurer(120, 0);
        Alerte alerte = mesAlertes().get(0);
        for (int essai = 1; essai <= 3; essai++) {
            assertTrue(alerteService.enAttente().contains(alerte.getIdAlerte()));
            alerteService.envoyer(alerte.getIdAlerte());
            assertEquals(essai, alerte.getTentatives());
            assertFalse(alerteService.enAttente().contains(alerte.getIdAlerte())); // pause avant le prochain essai
            alerte.setDernierEssai(maintenant.minusMinutes(10));
        }
        assertEquals(StatutAlerte.ECHEC, alerte.getStatut());
        assertEquals("Gmail en panne", alerte.getErreur());

        alerteService.renvoyer(alerte.getIdAlerte());
        assertEquals(StatutAlerte.EN_ATTENTE, alerte.getStatut());
        assertThrows(IllegalArgumentException.class, () -> alerteService.renvoyer(alerte.getIdAlerte()));
    }

    @Test
    void desabonnement_parLienEmail_annuleLEnvoi() {
        alerteService.abonner(zone.getIdZone());
        mesurer(120, 0);
        alerteService.desabonnerParJeton(
                abonnementRepository.findByUserIdAndZone_IdZone(USER, zone.getIdZone()).orElseThrow().getJeton());
        abonnementRepository.flush();
        alerteService.envoyer(mesAlertes().get(0).getIdAlerte());
        verify(emailService, never()).envoyer(any(), anyString());
        assertEquals(StatutAlerte.ANNULE, mesAlertes().get(0).getStatut());
        assertTrue(alerteService.mesAbonnements().isEmpty());
    }

    @Test
    void abonnement_unSeulParZone_etAdresseMiseAJour() {
        alerteService.abonner(zone.getIdZone());
        connecter(USER, "nouvelle@example.com", "ROLE_user");
        alerteService.abonner(zone.getIdZone());
        assertEquals(1, alerteService.mesAbonnements().size());
        assertEquals("nouvelle@example.com", alerteService.mesAbonnements().get(0).email());

        connecter(USER, " ", "ROLE_user");
        assertThrows(IllegalArgumentException.class, () -> alerteService.abonner(zone.getIdZone()));
    }

    @Test
    void historiqueAdmin_cacheLAdresse() {
        alerteService.abonner(zone.getIdZone());
        mesurer(120, 0);
        assertEquals("t***@example.com", alerteService.historique().get(0).email());
    }

    @Test
    void zonePersonnelleDunAutre_refusee() {
        zone.setProprietaireId(1L);
        assertThrows(ResourceNotFoundException.class, () -> alerteService.abonner(zone.getIdZone()));
    }
}
