package tn.esprit.air_et_sante;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static tn.esprit.air_et_sante.DonneesTest.polluant;
import static tn.esprit.air_et_sante.DonneesTest.releve;
import static tn.esprit.air_et_sante.DonneesTest.zone;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.config.DonneesInitiales;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.OrigineZone;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;
import tn.esprit.air_et_sante.domain.enums.TypeZone;
import tn.esprit.air_et_sante.feignClient.OpenMeteoClient;
import tn.esprit.air_et_sante.producer.AirQualityProducer;
import tn.esprit.air_et_sante.repository.IAirReadingRepository;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IPollutantRepository;
import tn.esprit.air_et_sante.service.IAirReadingService;
import tn.esprit.air_et_sante.web.dto.OpenMeteoResponse;
import tn.esprit.air_et_sante.web.dto.ZoneQualiteDTO;

/** Import automatique, qualité par zone et données de départ. Rollback après chaque test. */
@SpringBootTest
@Transactional
class ImportOpenMeteoTest {

    // Plus tard que tout relevé déjà en base
    private static final LocalDateTime HEURE = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.HOURS);

    @MockitoBean private OpenMeteoClient openMeteoClient;
    @MockitoBean private AirQualityProducer airQualityProducer;
    @Autowired private IAirReadingService airReadingService;
    @Autowired private IAirZoneRepository airZoneRepository;
    @Autowired private IPollutantRepository pollutantRepository;
    @Autowired private IAirReadingRepository airReadingRepository;
    @Autowired private DonneesInitiales donneesInitiales;

    private AirZone zone;

    @BeforeEach
    void setUp() {
        donneesInitiales.creer();
        zone = airZoneRepository.save(zone("Zone import", TypeZone.COTIER));
    }

    private void openMeteoRepond(LocalDateTime heure, double pm25) {
        OpenMeteoResponse reponse = new OpenMeteoResponse(
                new OpenMeteoResponse.Current(heure, 10.0, pm25, 100.0, 5.0, 2.0, 60.0));
        when(openMeteoClient.getAirQuality(any(), any(), anyString(), anyString())).thenReturn(reponse);
        when(openMeteoClient.getAirQualities(anyString(), anyString(), anyString(), anyString())).thenAnswer(
                appel -> Collections.nCopies(((String) appel.getArgument(0)).split(",").length, reponse));
    }

    @Test
    void importDeToutesLesZones_sansDoublon() {
        openMeteoRepond(HEURE, 10);

        int attendu = (int) airZoneRepository.count() * 6;
        assertTrue(airReadingService.importerToutesLesZones() >= attendu);
        assertEquals(0, airReadingService.importerToutesLesZones());
        assertTrue(airReadingService.importerOpenMeteo(zone.getIdZone()).isEmpty());

        openMeteoRepond(HEURE.plusHours(1), 10);
        assertTrue(airReadingService.importerToutesLesZones() >= attendu);
    }

    @Test
    void importHoraire_publieSeulementSiLeNiveauChange() {
        openMeteoRepond(HEURE, 10);
        airReadingService.importerToutesLesZones();
        clearInvocations(airQualityProducer);

        openMeteoRepond(HEURE.plusHours(1), 12); // toujours BON
        airReadingService.importerToutesLesZones();
        verify(airQualityProducer, never()).publier(argThat(e -> "Zone import".equals(e.zone())));

        openMeteoRepond(HEURE.plusHours(2), 80); // seuil 50 : TRES_MAUVAIS
        airReadingService.importerToutesLesZones();
        verify(airQualityProducer).publier(argThat(e -> "Zone import".equals(e.zone())
                && e.ancienNiveau() == IndiceQualiteAir.BON && e.nouveauNiveau() == IndiceQualiteAir.TRES_MAUVAIS));
    }

    @Test
    void qualiteDuneZone_estCelleDuPirePolluant() {
        Pollutant bon = pollutantRepository.save(polluant("Q1", 100));
        Pollutant mauvais = pollutantRepository.save(polluant("Q2", 100));
        LocalDateTime maintenant = LocalDateTime.now();
        airReadingRepository.save(releve(zone, mauvais, 120, maintenant.minusHours(1), IndiceQualiteAir.MAUVAIS));
        airReadingRepository.save(releve(zone, bon, 10, maintenant, IndiceQualiteAir.BON));

        ZoneQualiteDTO qualite = qualite();
        assertEquals(IndiceQualiteAir.MAUVAIS, qualite.indice());
        assertEquals("Q2", qualite.polluant());
        assertFalse(qualite.ancienne());

        // Le relevé MAUVAIS devient trop vieux par rapport au plus récent : il ne compte plus
        airReadingRepository.save(releve(zone, bon, 10, maintenant.plusHours(5), IndiceQualiteAir.BON));
        assertEquals(IndiceQualiteAir.BON, qualite().indice());
    }

    @Test
    void qualiteAncienne_signalee() {
        Pollutant p = pollutantRepository.save(polluant("Q1", 100));
        airReadingRepository.save(releve(zone, p, 10, LocalDateTime.now().minusDays(2), IndiceQualiteAir.BON));

        assertTrue(qualite().ancienne());
    }

    @Test
    void donneesInitiales_24GouvernoratsUneSeuleFois() {
        donneesInitiales.creer();

        assertEquals(24, airZoneRepository.findAll().stream()
                .filter(z -> z.getOrigine() == OrigineZone.GOUVERNORAT).count());
        assertFalse(pollutantRepository.findBySymboleIgnoreCase("NO2").isEmpty());
    }

    @Test
    void purge_gardeLesRelevesSaisisALaMain() {
        Pollutant p = pollutantRepository.save(polluant("Q1", 100));
        LocalDateTime vieux = LocalDateTime.now().minusDays(400);
        var api = airReadingRepository.save(releve(zone, p, 10, vieux, IndiceQualiteAir.BON));
        var manuel = releve(zone, p, 10, vieux, IndiceQualiteAir.BON);
        manuel.setSource(SourceReleve.CAPTEUR);
        airReadingRepository.saveAndFlush(manuel);

        airReadingRepository.supprimerAvant(SourceReleve.API, LocalDateTime.now().minusDays(399));

        List<Long> restants = airReadingRepository.findByAirZone_IdZoneOrderByDateMesureDesc(zone.getIdZone())
                .stream().map(r -> r.getIdReading()).toList();
        assertFalse(restants.contains(api.getIdReading()));
        assertTrue(restants.contains(manuel.getIdReading()));
    }

    private ZoneQualiteDTO qualite() {
        return airReadingService.qualiteParZone().stream()
                .filter(q -> q.zoneId().equals(zone.getIdZone())).findFirst().orElseThrow();
    }
}
