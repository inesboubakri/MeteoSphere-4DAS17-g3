package tn.esprit.air_et_sante;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.*;
import tn.esprit.air_et_sante.domain.enums.*;
import tn.esprit.air_et_sante.repository.*;
import tn.esprit.air_et_sante.scheduler.IndiceManquantScheduler;
import tn.esprit.air_et_sante.web.dto.PollutionMoyenneZoneDTO;
import tn.esprit.air_et_sante.web.dto.TopZonePollueeDTO;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static tn.esprit.air_et_sante.DonneesTest.*;

/** Query Methods, requêtes JPQL et scheduler. Rollback après chaque test. */
@SpringBootTest
@Transactional
class RepositoryQueriesTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 10, 9, 0);

    @Autowired private IAirZoneRepository airZoneRepository;
    @Autowired private IPollutantRepository pollutantRepository;
    @Autowired private IPollutionSourceRepository pollutionSourceRepository;
    @Autowired private IAirReadingRepository airReadingRepository;
    @Autowired private IHealthAdviceRepository healthAdviceRepository;
    @Autowired private ISensitivityCacheRepository sensitivityCacheRepository;
    @Autowired private IndiceManquantScheduler indiceManquantScheduler;

    private AirZone zone;
    private AirZone propre;
    private Pollutant p1;
    private Pollutant p2;
    private AirReading ancien;
    private AirReading recent;
    private AirReading autrePolluant;

    @BeforeEach
    void setUp() {
        zone = airZoneRepository.save(zone("ZoneJpqlTest A", TypeZone.INDUSTRIEL));
        propre = airZoneRepository.save(zone("ZoneJpqlTest B", TypeZone.COTIER));
        p1 = pollutantRepository.save(polluant("JPQL1", 100));
        p2 = pollutantRepository.save(polluant("JPQL2", 50));
        ancien = airReadingRepository.save(releve(zone, p1, 200, BASE, IndiceQualiteAir.TRES_MAUVAIS));
        recent = airReadingRepository.save(releve(zone, p1, 40, BASE.plusDays(1), IndiceQualiteAir.BON));
        autrePolluant = airReadingRepository.save(releve(zone, p2, 60, BASE, IndiceQualiteAir.MAUVAIS));
        airReadingRepository.save(releve(propre, p1, 100, BASE, IndiceQualiteAir.MOYEN)); // = seuil : pas un dépassement
    }

    @Test
    void zones_parTypeEtParNom() {
        assertTrue(airZoneRepository.findByType(TypeZone.COTIER).contains(propre));
        assertFalse(airZoneRepository.findByType(TypeZone.COTIER).contains(zone));
        assertEquals(2, airZoneRepository.findByNomContainingIgnoreCase("zonejpqltest").size());
    }

    @Test
    void polluants_symboleEnDouble_renvoieUneListe() {
        pollutantRepository.save(polluant("jpql1", 10));

        assertEquals(2, pollutantRepository.findBySymboleIgnoreCase("JPQL1").size());
    }

    @Test
    void sources_parZoneEtParPolluant() {
        PollutionSource source = pollutionSourceRepository.save(source(zone, p1));

        assertEquals(List.of(source), pollutionSourceRepository.findByAirZone_IdZone(zone.getIdZone()));
        assertEquals(List.of(source), pollutionSourceRepository.findByPollutants_IdPollutant(p1.getIdPollutant()));
        assertTrue(pollutionSourceRepository.findByPollutants_IdPollutant(p2.getIdPollutant()).isEmpty());
    }

    @Test
    void conseils_parPolluantNiveauProfil() {
        HealthAdvice conseil = healthAdviceRepository.save(
                conseil(p1, IndiceQualiteAir.MAUVAIS, ProfilSante.ENFANT, "Rentrez"));

        assertEquals(List.of(conseil), healthAdviceRepository.findByPollutant_IdPollutantAndNiveauAndProfil(
                p1.getIdPollutant(), IndiceQualiteAir.MAUVAIS, ProfilSante.ENFANT));
        assertTrue(healthAdviceRepository.findByPollutant_IdPollutantAndNiveauAndProfil(
                p1.getIdPollutant(), IndiceQualiteAir.BON, ProfilSante.ENFANT).isEmpty());
    }

    @Test
    void releves_parIndice_pagine() {
        Page<AirReading> page = airReadingRepository.findByIndice(IndiceQualiteAir.BON, PageRequest.of(0, 1));

        assertEquals(1, page.getContent().size());
        assertEquals(IndiceQualiteAir.BON, page.getContent().get(0).getIndice());
    }

    @Test
    void releves_rechercheSurUnePeriode_bornesIncluses() {
        Long z = zone.getIdZone();
        Long p = p1.getIdPollutant();

        assertEquals(List.of(ancien, recent),
                airReadingRepository.rechercherReleves(z, p, BASE, BASE.plusDays(1)));
        assertEquals(List.of(ancien),
                airReadingRepository.rechercherReleves(z, p, BASE, BASE.plusHours(1)));
    }

    @Test
    void derniersReleves_unParPolluant_memeADateEgale() {
        assertEquals(List.of(recent, autrePolluant), airReadingRepository.derniersReleves(zone.getIdZone()));

        AirReading memeDate = airReadingRepository.save(
                releve(zone, p1, 45, recent.getDateMesure(), IndiceQualiteAir.BON));
        assertEquals(List.of(memeDate, autrePolluant), airReadingRepository.derniersReleves(zone.getIdZone()));
    }

    @Test
    void moyenneParZone() {
        PollutionMoyenneZoneDTO moyenne = airReadingRepository.pollutionMoyenneParZone().stream()
                .filter(m -> m.zoneId().equals(zone.getIdZone()) && m.pollutantId().equals(p1.getIdPollutant()))
                .findFirst().orElseThrow();

        assertEquals(120.0, moyenne.concentrationMoyenne(), 0.001);
    }

    @Test
    void topZones_compteSeulementLesDepassements() {
        List<TopZonePollueeDTO> top = airReadingRepository.topZonesPolluees(PageRequest.of(0, 1000));

        assertEquals(2L, top.stream().filter(t -> t.zoneId().equals(zone.getIdZone()))
                .findFirst().orElseThrow().nombreDepassements());
        assertTrue(top.stream().noneMatch(t -> t.zoneId().equals(propre.getIdZone())));
    }

    @Test
    void depassementsDepuisUneDate() {
        List<AirReading> resultat = airReadingRepository.trouverDepassementsDepuis(BASE);

        assertTrue(resultat.containsAll(List.of(ancien, autrePolluant)));
        assertFalse(resultat.contains(recent));
        assertFalse(airReadingRepository.trouverDepassementsDepuis(BASE.plusHours(1)).contains(ancien));
    }

    @Test
    void scheduler_completeSeulementLesIndicesManquants() {
        AirReading sansIndice = airReadingRepository.save(releve(zone, p1, 140, BASE, null));

        indiceManquantScheduler.completerIndices();

        assertEquals(IndiceQualiteAir.MAUVAIS, sansIndice.getIndice());
        assertEquals(IndiceQualiteAir.TRES_MAUVAIS, ancien.getIndice());
    }

    @Test
    void statistiquesParProfil() {
        long avant = compter(ProfilSante.SPORTIF);
        sensitivityCacheRepository.save(profil(888_004L, ProfilSante.SPORTIF));
        sensitivityCacheRepository.save(profil(888_005L, ProfilSante.SPORTIF));

        assertEquals(avant + 2, compter(ProfilSante.SPORTIF));
    }

    private long compter(ProfilSante profil) {
        return sensitivityCacheRepository.statistiquesParProfil().stream()
                .filter(s -> s.profil() == profil).mapToLong(s -> s.nombrePersonnes()).sum();
    }
}
