package tn.esprit.air_et_sante;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import feign.FeignException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.config.UtilisateurCourant;
import tn.esprit.air_et_sante.domain.ConseilExterne;
import tn.esprit.air_et_sante.domain.SensitivityCache;
import tn.esprit.air_et_sante.domain.TachePlanifiee;
import tn.esprit.air_et_sante.domain.enums.*;
import tn.esprit.air_et_sante.exception.ChampInvalideException;
import tn.esprit.air_et_sante.feignClient.*;
import tn.esprit.air_et_sante.repository.*;
import tn.esprit.air_et_sante.scheduler.*;
import tn.esprit.air_et_sante.service.IConseilExterneService;
import tn.esprit.air_et_sante.service.ITachePlanifieeService;
import tn.esprit.air_et_sante.web.dto.*;

/** Fréquence des tâches et conseils des API de santé, sans vrai appel. Rollback après chaque test. */
@SpringBootTest
@Transactional
class TacheEtConseilExterneTest {

    private static final LocalDateTime MIDI = LocalDateTime.of(2026, 1, 10, 12, 0);

    @MockitoBean private ImportOpenMeteoScheduler importScheduler;
    @MockitoBean private DepassementSeuilScheduler depassementScheduler;
    @MockitoBean private AlerteScheduler alerteScheduler;
    @MockitoBean private CdcClient cdcClient;
    @MockitoBean private MyHealthfinderClient myHealthfinderClient;
    @MockitoBean private TraductionClient traductionClient;
    @MockitoBean private UtilisateurCourant utilisateurCourant;
    @Autowired private ITachePlanifieeService tacheService;
    @Autowired private IConseilExterneService conseilService;
    @Autowired private ITachePlanifieeRepository tacheRepository;
    @Autowired private IConseilExterneRepository conseilRepository;
    @Autowired private ISensitivityCacheRepository cacheRepository;

    @BeforeEach
    void setUp() {
        tacheRepository.deleteAll();
        conseilRepository.deleteAll();
        enregistrer(NomTache.IMPORT_OPEN_METEO, LocalDateTime.now().minusMinutes(1).withNano(0));
        enregistrer(NomTache.DEPASSEMENTS_SEUIL, LocalDateTime.now().plusHours(1).withNano(0));
    }

    private void enregistrer(NomTache nom, LocalDateTime prochaine) {
        tacheRepository.saveAndFlush(tache(nom, 1, UniteFrequence.HEURES, null, prochaine));
    }

    private static TachePlanifiee tache(NomTache nom, int intervalle, UniteFrequence unite, LocalTime heure, LocalDateTime prochaine) {
        return new TachePlanifiee(nom, intervalle, unite, heure, true, prochaine, null, null, null);
    }

    private static TachePlanifieeDTO frequence(int intervalle, UniteFrequence unite, LocalTime heure) {
        return TachePlanifieeDTO.builder().intervalle(intervalle).unite(unite).heure(heure).active(true).build();
    }

    // ===================== Tâches planifiées =====================

    @Test
    void frequence_minutesHeuresEtJours() {
        TachePlanifieeDTO dto = tacheService.update(NomTache.IMPORT_OPEN_METEO, frequence(10, UniteFrequence.MINUTES, LocalTime.NOON));
        assertNull(dto.getHeure()); // l'heure ne sert que pour les jours
        assertTrue(dto.getProchaineExecution().isBefore(LocalDateTime.now().plusMinutes(11)));

        dto = tacheService.update(NomTache.IMPORT_OPEN_METEO, frequence(10, UniteFrequence.HEURES, null));
        assertTrue(dto.getProchaineExecution().isAfter(LocalDateTime.now().plusHours(9)));

        TachePlanifiee quotidienne = tache(NomTache.DEPASSEMENTS_SEUIL, 2, UniteFrequence.JOURS, LocalTime.of(7, 0), MIDI);
        assertEquals(LocalDateTime.of(2026, 1, 11, 7, 0), quotidienne.premiereExecution(MIDI));
        assertEquals(LocalDateTime.of(2026, 1, 10, 7, 0), quotidienne.premiereExecution(MIDI.withHour(5)));
    }

    @Test
    void executionSuivante_neSeDecalePas_etRattrapeUnArret() {
        TachePlanifiee t = tache(NomTache.IMPORT_OPEN_METEO, 1, UniteFrequence.HEURES, null, MIDI.withMinute(5));
        assertEquals(MIDI.withHour(13).withMinute(5), t.executionSuivante(MIDI.withMinute(5).withSecond(29)));
        assertEquals(MIDI.withHour(16).withMinute(5), t.executionSuivante(MIDI.withHour(15).withMinute(30)));
        assertEquals(MIDI.withHour(14).withMinute(5), t.executionSuivante(MIDI.withHour(13).withMinute(5)));
        // Lancée à midi la première fois, puis toujours à l'heure choisie
        TachePlanifiee hebdo = tache(NomTache.IMPORT_CONSEILS, 7, UniteFrequence.JOURS, LocalTime.of(3, 0), MIDI);
        assertEquals(LocalDateTime.of(2026, 1, 17, 3, 0), hebdo.executionSuivante(MIDI));
    }

    @Test
    void frequencesInvalides_refusees() {
        assertEquals(Set.of("intervalle"), champs(frequence(5, UniteFrequence.MINUTES, null)));  // minimum de 10 minutes
        assertEquals(Set.of("intervalle"), champs(frequence(31, UniteFrequence.JOURS, LocalTime.NOON)));
        assertEquals(Set.of("heure"), champs(frequence(1, UniteFrequence.JOURS, null)));
    }

    private Set<String> champs(TachePlanifieeDTO dto) {
        return assertThrows(ChampInvalideException.class, () -> tacheService.update(NomTache.IMPORT_OPEN_METEO, dto))
                .getErreurs().keySet();
    }

    @Test
    void tacheDue_lanceeUneSeuleFois() {
        when(importScheduler.importer()).thenReturn(12);

        tacheService.executerTachesDues();
        tacheService.executerTachesDues();

        verify(importScheduler, times(1)).importer();
        verify(depassementScheduler, never()).alerterDepassements(); // prévue dans une heure
        TachePlanifieeDTO dto = tacheService.findByNom(NomTache.IMPORT_OPEN_METEO);
        assertEquals("12 relevé(s) ajouté(s).", dto.getDernierResultat());
        assertTrue(dto.getProchaineExecution().isAfter(LocalDateTime.now()));
    }

    @Test
    void deuxInstances_uneSeuleReserve() {
        LocalDateTime prevue = tacheRepository.findById(NomTache.IMPORT_OPEN_METEO).orElseThrow().getProchaineExecution();
        assertEquals(1, tacheRepository.reserver(NomTache.IMPORT_OPEN_METEO, prevue, prevue.plusHours(1)));
        assertEquals(0, tacheRepository.reserver(NomTache.IMPORT_OPEN_METEO, prevue, prevue.plusHours(1)));
    }

    @Test
    void tacheInactive_nePartPas_etPanneNotee() {
        TachePlanifieeDTO dto = frequence(1, UniteFrequence.HEURES, null);
        dto.setActive(false);
        assertNull(tacheService.update(NomTache.IMPORT_OPEN_METEO, dto).getProchaineExecution());
        tacheService.executerTachesDues();
        verify(importScheduler, never()).importer();

        when(importScheduler.importer()).thenThrow(new IllegalStateException("panne"));
        assertFalse(tacheService.executer(NomTache.IMPORT_OPEN_METEO).getDerniereReussie()); // « Lancer maintenant »
    }

    // ===================== Conseils officiels =====================

    private void apisRepondent() {
        when(cdcClient.lireFiche(anyString())).thenReturn(new CdcResponse(new CdcResponse.Fiche("""
                <h2>Control</h2><p>Asthma is a disease that affects your lungs.</p><ul><li>Wash your bedding weekly and dry it.</li>
                <li>Pay attention to <b>air quality</b> forecasts on radio.</li><li>Check out this online tool to learn more.</li></ul>
                """, "https://www.cdc.gov/asthma")));
        when(myHealthfinderClient.lireFiche(anyString())).thenReturn(null); // une API en panne n'arrête pas l'autre
        when(traductionClient.traduire(anyString())).thenAnswer(a -> new TraductionResponse(
                new TraductionResponse.Donnees("FR " + a.getArgument(0)), "200", false));
    }

    @Test
    void import_gardeLesConseils_traduit_etSansDoublon() {
        apisRepondent();

        assertEquals(4, conseilService.importer()); // deux phrases pour l'asthme, deux pour les enfants
        assertEquals(0, conseilService.importer());

        ConseilExterne premier = conseilRepository.findAllByOrderByIdConseil().get(0);
        assertEquals("Pay attention to air quality forecasts on radio.", premier.getTexteOriginal());
        assertTrue(premier.getTexte().startsWith("FR "));
        assertEquals(StatutConseil.A_VERIFIER, premier.getStatut());
        assertEquals(ProfilSante.ASTHMATIQUE, premier.getProfil());
    }

    @Test
    void traductionRefusee_repriseAuProchainImport() {
        apisRepondent();
        when(traductionClient.traduire(anyString())).thenReturn(
                new TraductionResponse(new TraductionResponse.Donnees("MYMEMORY WARNING"), "429", true));
        assertEquals(0, conseilService.importer());
        apisRepondent();
        assertEquals(4, conseilService.importer());
    }

    @Test
    void toutesLesApisEnPanne_importEnEchec() {
        when(cdcClient.lireFiche(anyString())).thenThrow(mock(FeignException.class));
        assertThrows(IllegalStateException.class, conseilService::importer);
    }

    @Test
    void pourMoi_selonLeProfil_sansLesMasques() {
        ConseilExterne asthme = conseil(ProfilSante.ASTHMATIQUE, null);
        ConseilExterne dehors = conseil(null, SituationSante.TRAVAIL_DEHORS);
        conseil(ProfilSante.SPORTIF, null);
        conseil(null, SituationSante.FEMME_ENCEINTE);
        SensitivityCache profil = new SensitivityCache();
        profil.setUserId(987654L);
        profil.setProfil(ProfilSante.ASTHMATIQUE);
        profil.setSituations(Set.of(SituationSante.TRAVAIL_DEHORS));
        cacheRepository.saveAndFlush(profil);
        when(utilisateurCourant.id()).thenReturn(java.util.Optional.of(987654L));

        assertEquals(List.of(asthme.getIdConseil(), dehors.getIdConseil()),
                conseilService.pourMoi().stream().map(ConseilExterneDTO::getId).toList());
        conseilService.masquer(asthme.getIdConseil());
        assertEquals(1, conseilService.pourMoi().size());
    }

    private ConseilExterne conseil(ProfilSante profil, SituationSante situation) {
        return conseilRepository.saveAndFlush(new ConseilExterne(null, profil, situation, "Original", "Un texte de conseil.",
                "CDC", "https://www.cdc.gov", StatutConseil.A_VERIFIER, LocalDateTime.now()));
    }
}
