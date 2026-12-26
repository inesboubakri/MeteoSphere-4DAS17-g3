package tn.esprit.air_et_sante;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.*;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.producer.AirQualityProducer;
import tn.esprit.air_et_sante.repository.*;
import tn.esprit.air_et_sante.service.IAirReadingService;
import tn.esprit.air_et_sante.service.IHealthAdviceService;
import tn.esprit.air_et_sante.service.factory.NotificationFactory;
import tn.esprit.air_et_sante.web.dto.AirReadingRequestDTO;
import tn.esprit.air_et_sante.web.dto.AirReadingResponseDTO;
import tn.esprit.air_et_sante.web.dto.ConseilPersonnaliseDTO;
import tn.esprit.air_et_sante.web.dto.SyntheseZoneDTO;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static tn.esprit.air_et_sante.DonneesTest.*;

/** Calcul de l'indice (Strategy + Factory), notifications (Observer) et conseils personnalisés. */
@SpringBootTest
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class AirReadingServiceTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 10, 9, 0);

    // Les tests n'envoient pas de vrais messages dans RabbitMQ
    @MockitoBean private AirQualityProducer airQualityProducer;
    @Autowired private IAirReadingService airReadingService;
    @Autowired private IHealthAdviceService healthAdviceService;
    @Autowired private NotificationFactory notificationFactory;
    @Autowired private IAirZoneRepository airZoneRepository;
    @Autowired private IAirReadingRepository airReadingRepository;
    @Autowired private IPollutantRepository pollutantRepository;
    @Autowired private IHealthAdviceRepository healthAdviceRepository;
    @Autowired private ISensitivityCacheRepository sensitivityCacheRepository;

    private AirZone zone;
    private Pollutant pollutant;

    @BeforeEach
    void setUp() {
        zone = airZoneRepository.save(zone("Zone service", TypeZone.INDUSTRIEL));
        pollutant = pollutantRepository.save(polluant("SRV", 100));
    }

    private AirReadingRequestDTO demande(double concentration, LocalDateTime date) {
        return AirReadingRequestDTO.builder().zoneId(zone.getIdZone()).pollutantId(pollutant.getIdPollutant())
                .concentration(concentration).dateMesure(date).source(SourceReleve.CAPTEUR).build();
    }

    @Test
    void indiceCalcule_auxBornesDeChaqueNiveau() {
        double[] concentrations = {0, 50, 51, 100, 101, 150, 151, 200, 201};
        IndiceQualiteAir[] attendus = {
                IndiceQualiteAir.BON, IndiceQualiteAir.BON,
                IndiceQualiteAir.MOYEN, IndiceQualiteAir.MOYEN,
                IndiceQualiteAir.MAUVAIS, IndiceQualiteAir.MAUVAIS,
                IndiceQualiteAir.TRES_MAUVAIS, IndiceQualiteAir.TRES_MAUVAIS,
                IndiceQualiteAir.DANGEREUX};

        for (int i = 0; i < concentrations.length; i++) {
            AirReadingResponseDTO dto = airReadingService.creer(demande(concentrations[i], BASE.plusMinutes(i)));
            assertEquals(attendus[i], dto.getIndice(), "concentration = " + concentrations[i]);
            assertEquals(concentrations[i] > 100, dto.getSeuilDepasse());
        }
    }

    @Test
    void indiceFourni_conserve_puisRecalculeSiAbsent() {
        AirReadingRequestDTO dto = demande(10, BASE);
        dto.setIndice(IndiceQualiteAir.DANGEREUX);
        AirReadingResponseDTO cree = airReadingService.creer(dto);
        assertEquals(IndiceQualiteAir.DANGEREUX, cree.getIndice());

        assertEquals(IndiceQualiteAir.MAUVAIS,
                airReadingService.update(cree.getId(), demande(120, BASE)).getIndice());
    }

    @Test
    void zoneOuPolluantInexistant_rejete() {
        AirReadingRequestDTO sansZone = demande(10, BASE);
        sansZone.setZoneId(ID_INEXISTANT);
        AirReadingRequestDTO sansPolluant = demande(10, BASE);
        sansPolluant.setPollutantId(ID_INEXISTANT);

        assertThrows(ResourceNotFoundException.class, () -> airReadingService.creer(sansZone));
        assertThrows(ResourceNotFoundException.class, () -> airReadingService.creer(sansPolluant));
    }

    @Test
    void notifications_seulementQuandLaSituationChange(CapturedOutput console) {
        airReadingService.creer(demande(150, BASE));                 // dépassement
        airReadingService.creer(demande(160, BASE.plusHours(1)));    // toujours au-dessus : rien
        airReadingService.creer(demande(20, BASE.minusHours(1)));    // relevé ancien : rien
        assertEquals(1, compter(console, "[EMAIL] Seuil depasse"));
        assertEquals(1, compter(console, "[SMS] Seuil depasse"));
        assertEquals(0, compter(console, "Retour a la normale"));

        airReadingService.creer(demande(20, BASE.plusHours(2)));     // retour à la normale
        assertEquals(1, compter(console, "[EMAIL] Retour a la normale"));
    }

    @Test
    void conseilsPersonnalises_dependentDuProfil() {
        sensitivityCacheRepository.save(profil(888_006L, ProfilSante.ASTHMATIQUE, pollutant));
        sensitivityCacheRepository.save(profil(888_007L, ProfilSante.ADULTE_SAIN));
        healthAdviceRepository.save(conseil(pollutant, IndiceQualiteAir.MAUVAIS,
                ProfilSante.ASTHMATIQUE, "Gardez votre traitement"));
        airReadingService.creer(demande(80, BASE)); // 80 % du seuil complet, 133 % du seuil sensible

        ConseilPersonnaliseDTO asthmatique = healthAdviceService
                .conseilsPersonnalises(888_006L, zone.getIdZone()).get(0);
        ConseilPersonnaliseDTO adulte = healthAdviceService
                .conseilsPersonnalises(888_007L, zone.getIdZone()).get(0);

        assertEquals(IndiceQualiteAir.MAUVAIS, asthmatique.niveau());
        assertEquals(List.of("Gardez votre traitement"), asthmatique.messages());
        assertTrue(asthmatique.polluantSurveille());
        assertEquals(IndiceQualiteAir.MOYEN, adulte.niveau());
        assertTrue(adulte.messages().isEmpty());
        assertThrows(ResourceNotFoundException.class,
                () -> healthAdviceService.conseilsPersonnalises(ID_INEXISTANT, zone.getIdZone()));
    }

    @Test
    void notificationFactory_choisitLeCanal() {
        assertNotNull(notificationFactory.creerObservateur("email"));
        assertNotSame(notificationFactory.creerObservateur("EMAIL"), notificationFactory.creerObservateur("SMS"));
        assertThrows(IllegalArgumentException.class, () -> notificationFactory.creerObservateur("FAX"));
    }

    private static int compter(CapturedOutput console, String texte) {
        return console.getOut().split(java.util.regex.Pattern.quote(texte), -1).length - 1;
    }

    @Test
    void synthese_moyenneMaximumEtIndice_surLaPeriodeSeulement() {
        AirZone zoneSynthese = airZoneRepository.save(zone("Zone synthese", TypeZone.COTIER));
        Pollutant p = pollutantRepository.save(polluant("SYN", 100));
        LocalDateTime maintenant = LocalDateTime.now();
        airReadingRepository.save(releve(zoneSynthese, p, 60, maintenant.minusHours(2), IndiceQualiteAir.MOYEN));
        airReadingRepository.save(releve(zoneSynthese, p, 180, maintenant.minusHours(1), IndiceQualiteAir.TRES_MAUVAIS));
        airReadingRepository.save(releve(zoneSynthese, p, 900, maintenant.minusDays(3), IndiceQualiteAir.DANGEREUX));

        SyntheseZoneDTO jour = synthese(1, zoneSynthese);
        assertEquals(120, jour.moyenne());
        assertEquals(180, jour.maximum());
        assertEquals(2, jour.nombreReleves());
        assertEquals(IndiceQualiteAir.MAUVAIS, jour.indice());
        assertEquals(3, synthese(7, zoneSynthese).nombreReleves());

        assertThrows(IllegalArgumentException.class, () -> airReadingService.synthese(0));
        assertThrows(IllegalArgumentException.class, () -> airReadingService.synthese(31));
    }

    private SyntheseZoneDTO synthese(int jours, AirZone z) {
        return airReadingService.synthese(jours).stream()
                .filter(s -> s.zoneId().equals(z.getIdZone())).findFirst().orElseThrow();
    }
}
