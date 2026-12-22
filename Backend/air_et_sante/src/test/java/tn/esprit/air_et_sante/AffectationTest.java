package tn.esprit.air_et_sante;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.TypeZone;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.*;
import tn.esprit.air_et_sante.service.IPollutionSourceService;
import tn.esprit.air_et_sante.service.ISensitivityCacheService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static tn.esprit.air_et_sante.DonneesTest.*;

/** Affectation / désaffectation des sources (zone, polluants) et des profils santé (polluants). */
@SpringBootTest
@Transactional
class AffectationTest {

    @Autowired private IPollutionSourceService pollutionSourceService;
    @Autowired private ISensitivityCacheService sensitivityCacheService;
    @Autowired private IAirZoneRepository airZoneRepository;
    @Autowired private IPollutantRepository pollutantRepository;
    @Autowired private IPollutionSourceRepository pollutionSourceRepository;
    @Autowired private ISensitivityCacheRepository sensitivityCacheRepository;

    private Long zoneId;
    private Long pollutantId;
    private Long sourceId;
    private Long cacheId;

    @BeforeEach
    void setUp() {
        zoneId = airZoneRepository.save(zone("Zone affectation", TypeZone.INDUSTRIEL)).getIdZone();
        pollutantId = pollutantRepository.save(polluant("AFF", 100)).getIdPollutant();
        sourceId = pollutionSourceRepository.save(source(null)).getIdSource(); // sans zone au départ
        cacheId = sensitivityCacheRepository.save(profil(888_003L, ProfilSante.ENFANT)).getIdCache();
    }

    @Test
    void source_affecterPuisDesaffecterZone() {
        pollutionSourceService.affecterSourceAZone(sourceId, zoneId);
        assertEquals(zoneId, pollutionSourceService.findById(sourceId).getZoneId());

        pollutionSourceService.desaffecterSourceDeZone(sourceId);
        assertNull(pollutionSourceService.findById(sourceId).getZoneId());
        assertThrows(IllegalArgumentException.class,
                () -> pollutionSourceService.desaffecterSourceDeZone(sourceId));
    }

    @Test
    void source_affecterPuisDesaffecterPolluant() {
        pollutionSourceService.affecterPolluantASource(sourceId, pollutantId);
        assertEquals(List.of(pollutantId), pollutionSourceService.findById(sourceId).getPollutantIds());
        assertThrows(IllegalArgumentException.class,
                () -> pollutionSourceService.affecterPolluantASource(sourceId, pollutantId));

        pollutionSourceService.desaffecterPolluantDeSource(sourceId, pollutantId);
        assertTrue(pollutionSourceService.findById(sourceId).getPollutantIds().isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> pollutionSourceService.desaffecterPolluantDeSource(sourceId, pollutantId));
    }

    @Test
    void profil_affecterPuisDesaffecterPolluant() {
        sensitivityCacheService.affecterPolluantAProfil(cacheId, pollutantId);
        assertEquals(List.of(pollutantId), sensitivityCacheService.findById(cacheId).getPollutantIds());

        sensitivityCacheService.desaffecterPolluantDeProfil(cacheId, pollutantId);
        assertTrue(sensitivityCacheService.findById(cacheId).getPollutantIds().isEmpty());
    }

    @Test
    void identifiantInexistant_rejete() {
        assertThrows(ResourceNotFoundException.class,
                () -> pollutionSourceService.affecterSourceAZone(sourceId, ID_INEXISTANT));
        assertThrows(ResourceNotFoundException.class,
                () -> pollutionSourceService.affecterPolluantASource(ID_INEXISTANT, pollutantId));
        assertThrows(ResourceNotFoundException.class,
                () -> sensitivityCacheService.affecterPolluantAProfil(cacheId, ID_INEXISTANT));
    }
}
