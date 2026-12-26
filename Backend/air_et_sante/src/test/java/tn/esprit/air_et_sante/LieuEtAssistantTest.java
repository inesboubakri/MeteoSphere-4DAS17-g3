package tn.esprit.air_et_sante;

import tn.esprit.air_et_sante.domain.SensitivityCache;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static tn.esprit.air_et_sante.DonneesTest.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.config.DonneesInitiales;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.*;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.feignClient.*;
import tn.esprit.air_et_sante.repository.*;
import tn.esprit.air_et_sante.service.*;
import tn.esprit.air_et_sante.web.dto.*;

/** Carte, zones personnelles, conseils du jour et assistant. Les services Internet sont simulés. */
@SpringBootTest
@Transactional
@TestPropertySource(properties = "gemini.api.key=cle-de-test")
class LieuEtAssistantTest {

    private static final Long USER = 888_200L;

    @MockitoBean private OpenMeteoClient openMeteoClient;
    @MockitoBean private NominatimClient nominatimClient;
    @MockitoBean private GeocodageClient geocodageClient;
    @MockitoBean private OverpassClient overpassClient;
    @MockitoBean private GeminiClient geminiClient;
    @Autowired private ILieuService lieuService;
    @Autowired private IAirZoneService airZoneService;
    @Autowired private IAirReadingService airReadingService;
    @Autowired private IHealthAdviceService healthAdviceService;
    @Autowired private IAssistantService assistantService;
    @Autowired private DonneesInitiales donneesInitiales;
    @Autowired private IAirZoneRepository airZoneRepository;
    @Autowired private IAirReadingRepository airReadingRepository;
    @Autowired private IPollutantRepository pollutantRepository;
    @Autowired private ISensitivityCacheRepository sensitivityCacheRepository;
    @Autowired private IHealthAdviceRepository healthAdviceRepository;

    @BeforeEach
    void setUp() {
        donneesInitiales.creer();
        connecter(USER, "test@example.com", "ROLE_user");
    }

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    private AirZoneDTO ajouter(String nom, double latitude) {
        return airZoneService.ajouterAMesZones(new MaZoneDTO(nom, latitude, 2.35));
    }

    @Test
    void zonesPersonnelles_priveesEtLimitees() {
        Long id = ajouter("Paris", 40).getId();
        assertThrows(IllegalArgumentException.class, () -> ajouter("Paris bis", 40.001));

        connecter(USER + 1, "autre@example.com", "ROLE_user");
        assertThrows(ResourceNotFoundException.class, () -> airZoneService.findById(id));
        assertThrows(ResourceNotFoundException.class, () -> airZoneService.retirerDeMesZones(id));
        assertThrows(ResourceNotFoundException.class, () -> airReadingService.findByZone(id));
        assertTrue(airZoneService.findAll().stream().noneMatch(z -> z.getId().equals(id)));

        connecter(USER + 2, "admin@example.com", "ROLE_admin");
        assertEquals("Paris", airZoneService.findById(id).getNom());

        connecter(USER, "test@example.com", "ROLE_user");
        for (int i = 1; i < 10; i++) {
            ajouter("Zone " + i, 40 + i);
        }
        assertThrows(IllegalArgumentException.class, () -> ajouter("Onzième", 60));
        airZoneService.retirerDeMesZones(id);
        assertNotNull(ajouter("Onzième", 60).getId());
    }

    @Test
    void pointClique_rienNestEnregistre() {
        when(openMeteoClient.getAirQuality(any(), any(), anyString(), anyString())).thenReturn(new OpenMeteoResponse(
                new OpenMeteoResponse.Current(LocalDateTime.now(), 10.0, 60.0, 100.0, 5.0, 2.0, 60.0)));
        when(nominatimClient.trouverNom(anyDouble(), anyDouble()))
                .thenReturn(new NominatimResponse("Paris", Map.of("country", "France", "country_code", "fr")));
        long avant = airReadingRepository.count();

        PointDTO point = lieuService.decrire(48.85, 2.35);

        assertEquals("Paris, France", point.nom());
        assertEquals(IndiceQualiteAir.MAUVAIS, point.indice()); // PM2.5 : 60 pour un seuil de 50
        assertEquals("PM2.5", point.polluant());
        assertEquals(6, point.mesures().size());
        assertFalse(point.conseil().messages().isEmpty());
        assertEquals(avant, airReadingRepository.count());
    }

    @Test
    void pointEnMer_sansNom() {
        when(openMeteoClient.getAirQuality(any(), any(), anyString(), anyString())).thenReturn(new OpenMeteoResponse(
                new OpenMeteoResponse.Current(LocalDateTime.now(), 10.0, 5.0, 100.0, 5.0, 2.0, 60.0)));
        when(nominatimClient.trouverNom(anyDouble(), anyDouble())).thenReturn(new NominatimResponse(null, null));
        assertNull(lieuService.decrire(35, 18).nom());
    }

    private static OverpassResponse.Element element(long id, double lat, String... tags) {
        Map<String, String> map = new java.util.HashMap<>();
        for (int i = 0; i < tags.length; i += 2) {
            map.put(tags[i], tags[i + 1]);
        }
        return new OverpassResponse.Element("way", id, lat, 10.0, null, map);
    }

    @Test
    void sourcesProches_trieesSansDoublonNiFauxPositif() {
        when(overpassClient.interroger(anyString())).thenReturn(new OverpassResponse(List.of(
                element(1, 33.90, "landuse", "industrial", "name:fr", "Parc municipal"),
                element(2, 33.90, "landuse", "industrial", "name", "Zone industrielle"),
                element(3, 33.95, "industrial", "chemical", "name:fr", "Groupe Chimique Tunisien"),
                element(4, 33.94, "man_made", "works", "name", "Groupe chimique"),
                element(5, 33.90, "highway", "trunk", "ref", "RN1"),
                element(6, 33.91, "highway", "trunk", "ref", "RN1"),
                element(7, 33.90, "power", "plant", "plant:source", "solar", "name", "Ferme"),
                element(8, 33.92, "power", "plant", "name", "Centrale de Ghannouch"))));

        List<SourceProcheDTO> sources = lieuService.sourcesProches(33.89, 10.0, false);

        assertEquals(List.of("Centrale de Ghannouch", "Groupe chimique", "Zone industrielle", "Route RN1"),
                sources.stream().map(SourceProcheDTO::nom).toList());
        assertEquals(TypeSourcePollution.CENTRALE, sources.get(0).type());
        assertEquals(4, sources.get(0).pollutantIds().size());

        lieuService.masquer("way/8");
        assertEquals(3, lieuService.sourcesProches(33.89, 10.0, false).size());
        assertTrue(lieuService.sourcesProches(33.89, 10.0, true).get(0).masquee());
        lieuService.afficher("way/8");
        assertEquals(4, lieuService.sourcesProches(33.89, 10.0, false).size());
        verify(overpassClient, times(1)).interroger(anyString()); // le reste vient du cache
    }

    @Test
    void conseils_unParProfilEtParNiveau() {
        for (ProfilSante profil : ProfilSante.values()) {
            for (IndiceQualiteAir niveau : IndiceQualiteAir.values()) {
                assertNotNull(healthAdviceService.conseilGeneral(niveau, profil));
            }
        }
    }

    private AirZone zoneMesuree(double concentration) {
        AirZone zone = airZoneRepository.save(zone("Zone conseil", TypeZone.COTIER));
        Pollutant p = pollutantRepository.save(polluant("CJR", 100));
        airReadingRepository.save(releve(zone, p, concentration, LocalDateTime.now(), IndiceQualiteAir.MOYEN));
        return zone;
    }

    @Test
    void conseilDuJour_seulementLeNiveauActuelDuProfil() {
        Long zoneId = zoneMesuree(80).getIdZone();
        ConseilDuJourDTO adulte = healthAdviceService.conseilDuJour(zoneId);
        assertFalse(adulte.profilDefini());
        assertEquals(IndiceQualiteAir.MOYEN, adulte.niveau());

        sensitivityCacheRepository.save(profil(USER, ProfilSante.ASTHMATIQUE));
        ConseilDuJourDTO asthmatique = healthAdviceService.conseilDuJour(zoneId);
        assertEquals(IndiceQualiteAir.MAUVAIS, asthmatique.niveau());
        assertTrue(asthmatique.messages().get(0).general()); // le conseil général d'abord
        assertTrue(asthmatique.messages().stream().anyMatch(m -> m.profil() == ProfilSante.ASTHMATIQUE));
        assertTrue(asthmatique.messages().stream().noneMatch(m -> m.ageMin() != null || m.situation() != null));
        assertNotEquals(adulte.messages(), asthmatique.messages());
    }

    @Test
    void conseilDuJour_selonLAgeEtLaSituation() {
        SensitivityCache personne = profil(USER, ProfilSante.SPORTIF);
        personne.setAge(70);
        personne.getSituations().add(SituationSante.MALADIE_CARDIAQUE);
        sensitivityCacheRepository.saveAndFlush(personne);

        ConseilDuJourDTO dto = healthAdviceService.conseilDuJour(zoneMesuree(80).getIdZone());

        assertEquals(IndiceQualiteAir.MAUVAIS, dto.niveau()); // seuils plus bas : personne fragile
        assertEquals(1, dto.messages().stream().filter(m -> m.ageMin() != null).count());
        assertTrue(dto.messages().stream().anyMatch(m -> Integer.valueOf(65).equals(m.ageMin())));
        assertEquals(List.of(SituationSante.MALADIE_CARDIAQUE),
                dto.messages().stream().map(ConseilDuJourDTO.Message::situation).filter(java.util.Objects::nonNull).toList());
    }

    private static GeminiResponse reponse(String texte) {
        return new GeminiResponse(List.of(new GeminiResponse.Candidat(GeminiRequest.Contenu.de("model", texte))));
    }

    @Test
    void assistant_utiliseLesMesures_sansDonneePersonnelle() {
        AirZone zone = zoneMesuree(80);
        zone.setNom("Maison de Test");
        zone.setProprietaireId(USER);
        when(geminiClient.generer(anyString(), anyString(), any())).thenReturn(reponse("Bonjour"));

        ReponseAssistantDTO dto = assistantService.repondre(new QuestionDTO("Puis-je courir ?", zone.getIdZone(), null));

        assertTrue(dto.parIa());
        ArgumentCaptor<GeminiRequest> requete = ArgumentCaptor.forClass(GeminiRequest.class);
        verify(geminiClient).generer(anyString(), eq("cle-de-test"), requete.capture());
        String envoye = requete.getValue().toString();
        assertTrue(envoye.contains("CJR : 80.0"));
        assertFalse(envoye.contains("test@example.com"));
        assertFalse(envoye.contains(String.valueOf(USER)));
        assertFalse(envoye.contains("Maison de Test"));
    }

    @Test
    void assistant_iaEnPanne_repondAvecLesConseils() {
        when(geminiClient.generer(anyString(), anyString(), any())).thenThrow(new RuntimeException("quota"));
        ReponseAssistantDTO dto = assistantService.repondre(
                new QuestionDTO("Puis-je courir ?", zoneMesuree(80).getIdZone(), null));
        assertFalse(dto.parIa());
        assertTrue(dto.texte().contains("Zone conseil"));
        verify(geminiClient, times(2)).generer(anyString(), anyString(), any()); // modèle principal puis secours
    }

    @Test
    void assistant_dixQuestionsParMinute() {
        connecter(USER + 9, "x@example.com", "ROLE_user");
        when(geminiClient.generer(anyString(), anyString(), any())).thenReturn(reponse("ok"));
        QuestionDTO question = new QuestionDTO("?", zoneMesuree(10).getIdZone(), null);
        for (int i = 0; i < 10; i++) {
            assistantService.repondre(question);
        }
        assertThrows(IllegalArgumentException.class, () -> assistantService.repondre(question));
    }
}
