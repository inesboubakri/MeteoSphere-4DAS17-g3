package tn.esprit.air_et_sante;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.*;
import tn.esprit.air_et_sante.domain.enums.*;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.*;
import tn.esprit.air_et_sante.service.*;
import tn.esprit.air_et_sante.web.dto.*;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static tn.esprit.air_et_sante.DonneesTest.*;

/**
 * Démarrage de l'application, CRUD des services et suppressions en cascade.
 * Chaque test est annulé (rollback) à la fin : la base n'est pas modifiée.
 */
@SpringBootTest
@Transactional
class AirEtSanteApplicationTests {

    @Autowired private EntityManager em;
    @Autowired private IAirZoneService airZoneService;
    @Autowired private IPollutantService pollutantService;
    @Autowired private IPollutionSourceService pollutionSourceService;
    @Autowired private IHealthAdviceService healthAdviceService;
    @Autowired private ISensitivityCacheService sensitivityCacheService;
    @Autowired private IAirZoneRepository airZoneRepository;
    @Autowired private IPollutantRepository pollutantRepository;
    @Autowired private IPollutionSourceRepository pollutionSourceRepository;
    @Autowired private IAirReadingRepository airReadingRepository;
    @Autowired private IHealthAdviceRepository healthAdviceRepository;
    @Autowired private ISensitivityCacheRepository sensitivityCacheRepository;

    @Test
    void contextLoads() {
        // Vide volontairement : ce test vérifie seulement que le contexte Spring démarre sans erreur.
    }

    @Test
    void crudZone() {
        AirZoneDTO dto = AirZoneDTO.builder().nom("Zone CRUD").latitude(36.8).longitude(10.18)
                .type(TypeZone.COTIER).build();
        Long id = airZoneService.creer(dto).getId();
        assertNotNull(id);

        dto.setNom("Zone modifiée");
        airZoneService.update(id, dto);
        assertEquals("Zone modifiée", airZoneService.findById(id).getNom());

        airZoneService.deleteById(id);
        assertThrows(ResourceNotFoundException.class, () -> airZoneService.findById(id));
    }

    @Test
    void creationAvecIdentifiant_refusee() {
        AirZoneDTO zone = AirZoneDTO.builder().id(5L).nom("Zone").build();
        PollutantDTO polluant = PollutantDTO.builder().id(5L).seuilAlerte(10.0).build();

        assertThrows(IllegalArgumentException.class, () -> airZoneService.creer(zone));
        assertThrows(IllegalArgumentException.class, () -> pollutantService.creer(polluant));
    }

    @Test
    void modifierZone_conserveSourcesEtReleves() {
        AirZone zone = airZoneRepository.save(zone("Zone", TypeZone.COTIER));
        Pollutant p = pollutantRepository.save(polluant("T1", 100));
        pollutionSourceRepository.save(source(zone));
        airReadingRepository.save(releve(zone, p, 10, LocalDateTime.now(), IndiceQualiteAir.BON));
        em.flush();
        em.clear();

        airZoneService.update(zone.getIdZone(), AirZoneDTO.builder().nom("Zone B").latitude(1.0)
                .longitude(1.0).type(TypeZone.INDUSTRIEL).build());
        em.flush();
        em.clear();

        assertEquals(1, pollutionSourceRepository.findByAirZone_IdZone(zone.getIdZone()).size());
        assertEquals(1, airReadingRepository.findByAirZone_IdZoneOrderByDateMesureDesc(zone.getIdZone()).size());
    }

    @Test
    void supprimerZone_supprimeSourcesEtReleves_pasLePolluant() {
        AirZone zone = airZoneRepository.save(zone("Zone", TypeZone.COTIER));
        Pollutant p = pollutantRepository.save(polluant("T1", 100));
        PollutionSource source = pollutionSourceRepository.save(source(zone, p));
        AirReading releve = airReadingRepository.save(
                releve(zone, p, 10, LocalDateTime.now(), IndiceQualiteAir.BON));
        em.flush();
        em.clear();

        airZoneService.deleteById(zone.getIdZone());
        em.flush();
        em.clear();

        assertFalse(airZoneRepository.existsById(zone.getIdZone()));
        assertFalse(pollutionSourceRepository.existsById(source.getIdSource()));
        assertFalse(airReadingRepository.existsById(releve.getIdReading()));
        assertTrue(pollutantRepository.existsById(p.getIdPollutant()));
    }

    @Test
    void supprimerPolluant_retireLesLiens_etGardeSourceEtProfil() {
        AirZone zone = airZoneRepository.save(zone("Zone", TypeZone.COTIER));
        Pollutant p = pollutantRepository.save(polluant("T1", 100));
        Pollutant autre = pollutantRepository.save(polluant("T2", 100));
        PollutionSource source = pollutionSourceRepository.save(source(zone, p, autre));
        SensitivityCache cache = sensitivityCacheRepository.save(profil(888_001L, ProfilSante.ENFANT, p));
        AirReading releve = airReadingRepository.save(
                releve(zone, p, 10, LocalDateTime.now(), IndiceQualiteAir.BON));
        HealthAdvice conseil = healthAdviceRepository.save(
                conseil(p, IndiceQualiteAir.BON, ProfilSante.ENFANT, "ok"));
        em.flush();
        em.clear();

        pollutantService.deleteById(p.getIdPollutant());
        em.flush();
        em.clear();

        assertFalse(pollutantRepository.existsById(p.getIdPollutant()));
        assertFalse(airReadingRepository.existsById(releve.getIdReading()));
        assertFalse(healthAdviceRepository.existsById(conseil.getIdAdvice()));
        assertEquals(List.of(autre.getIdPollutant()),
                pollutionSourceService.findById(source.getIdSource()).getPollutantIds());
        assertTrue(sensitivityCacheService.findById(cache.getIdCache()).getPollutantIds().isEmpty());
    }

    @Test
    void crudConseilSante() {
        Long p = pollutantRepository.save(polluant("T1", 100)).getIdPollutant();
        HealthAdviceDTO dto = HealthAdviceDTO.builder().niveau(IndiceQualiteAir.MAUVAIS)
                .profil(ProfilSante.ASTHMATIQUE).message("Restez à l'intérieur").pollutantId(p).build();
        Long id = healthAdviceService.creer(dto).getId();

        dto.setMessage("Portez un masque");
        assertEquals("Portez un masque", healthAdviceService.update(id, dto).getMessage());

        dto.setPollutantId(ID_INEXISTANT);
        assertThrows(ResourceNotFoundException.class, () -> healthAdviceService.creer(dto));

        healthAdviceService.deleteById(id);
        assertThrows(ResourceNotFoundException.class, () -> healthAdviceService.findById(id));
    }

    @Test
    void profilSante_unSeulParUtilisateur_etDateRemplieParLeServeur() {
        Long p = pollutantRepository.save(polluant("T1", 100)).getIdPollutant();
        SensitivityCacheDTO dto = SensitivityCacheDTO.builder().userId(888_002L)
                .profil(ProfilSante.SPORTIF).pollutantIds(List.of(p, p)).build();

        SensitivityCacheDTO cree = sensitivityCacheService.creer(dto);

        assertNotNull(cree.getDateMiseAJour());
        assertEquals(List.of(p), cree.getPollutantIds()); // doublon retiré
        assertThrows(IllegalArgumentException.class, () -> sensitivityCacheService.creer(dto));

        // Sans pollutantIds, la modification conserve les polluants ; même utilisateur accepté
        SensitivityCacheDTO modif = SensitivityCacheDTO.builder().userId(888_002L)
                .profil(ProfilSante.ENFANT).build();
        SensitivityCacheDTO modifie = sensitivityCacheService.update(cree.getId(), modif);
        assertEquals(ProfilSante.ENFANT, modifie.getProfil());
        assertEquals(List.of(p), modifie.getPollutantIds());
    }
}
