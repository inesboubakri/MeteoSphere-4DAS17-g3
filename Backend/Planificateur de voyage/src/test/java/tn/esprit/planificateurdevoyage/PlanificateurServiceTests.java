package tn.esprit.planificateurdevoyage;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.planificateurdevoyage.domain.*;
import tn.esprit.planificateurdevoyage.domain.enums.*;
import tn.esprit.planificateurdevoyage.exception.ResourceNotFoundException;
import tn.esprit.planificateurdevoyage.repository.*;
import tn.esprit.planificateurdevoyage.service.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class PlanificateurServiceTests {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private IDestinationRepository destinationRepository;
    @MockitoBean
    private IDestinationClimateRepository climateRepository;
    @MockitoBean
    private ITripRepository tripRepository;
    @MockitoBean
    private ITripAlertRepository tripAlertRepository;
    @MockitoBean
    private ITripStopRepository tripStopRepository;
    @MockitoBean
    private IActivityRepository activityRepository;
    @MockitoBean
    private ITripActivityRepository tripActivityRepository;
    @MockitoBean
    private IPackingItemRepository packingItemRepository;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private IDestinationService destinationService;
    @Autowired
    private IDestinationClimateService climateService;
    @Autowired
    private ITripService tripService;
    @Autowired
    private IActivityService activityService;
    @Autowired
    private IPackingItemService packingItemService;

    @BeforeEach
    void setupMockMvc() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void testDestinationCrudAndBestPeriod() {
        Destination dest = Destination.builder()
                .id("dest-1")
                .nom("Djerba")
                .pays("Tunisie")
                .type(DestinationType.PLAGE)
                .latitude(33.8076)
                .longitude(10.8451)
                .build();

        when(destinationRepository.save(any(Destination.class))).thenReturn(dest);
        when(destinationRepository.findById("dest-1")).thenReturn(Optional.of(dest));

        Destination created = destinationService.create(Destination.builder()
                .nom("Djerba").pays("Tunisie").type(DestinationType.PLAGE).build());
        assertEquals("Djerba", created.getNom());

        DestinationClimate cMay = DestinationClimate.builder()
                .id("c-5").mois(5).scoreSaison(9.5).destination(dest).build();
        DestinationClimate cJan = DestinationClimate.builder()
                .id("c-1").mois(1).scoreSaison(6.0).destination(dest).build();
        when(climateRepository.findByDestinationIdOrderByMoisAsc("dest-1")).thenReturn(List.of(cJan, cMay));

        List<DestinationClimate> best = destinationService.getBestPeriod("dest-1");
        assertEquals(2, best.size());
        assertEquals(5, best.get(0).getMois());

        destinationService.deleteById("dest-1");
        verify(destinationRepository).deleteById("dest-1");
    }

    @Test
    void testTripCrudAndValidation() {
        Trip trip = Trip.builder()
                .id("trip-1")
                .userId("user-42")
                .titre("Séjour à Djerba")
                .dateDebut(LocalDate.of(2026, 5, 10))
                .dateFin(LocalDate.of(2026, 5, 17))
                .statut(TripStatus.PLANIFIE)
                .nbVoyageurs(2)
                .build();

        when(tripRepository.save(any(Trip.class))).thenReturn(trip);
        when(tripRepository.findById("trip-1")).thenReturn(Optional.of(trip));

        Trip created = tripService.create(trip);
        assertEquals("Séjour à Djerba", created.getTitre());
        assertEquals("Séjour à Djerba", tripService.findById("trip-1").getTitre());

        Trip invalid = Trip.builder()
                .titre("Invalid")
                .dateDebut(LocalDate.of(2026, 5, 17))
                .dateFin(LocalDate.of(2026, 5, 10))
                .build();
        assertThrows(IllegalArgumentException.class, () -> tripService.create(invalid));

        when(tripRepository.findById("missing")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> tripService.findById("missing"));
    }

    @Test
    void testActivityAndPackingItem() {
        Activity act = Activity.builder()
                .id("act-1").nom("Plongée").type(ActivityType.EXTERIEUR).build();
        when(activityRepository.save(any(Activity.class))).thenReturn(act);
        when(activityRepository.findById("act-1")).thenReturn(Optional.of(act));

        assertEquals("Plongée", activityService.create(act).getNom());

        PackingItem item = PackingItem.builder()
                .id("pack-1").objet("Crème solaire").categorie(PackingCategory.PROTECTION_SOLAIRE).coche(false).build();
        when(packingItemRepository.findById("pack-1")).thenReturn(Optional.of(item));
        when(packingItemRepository.save(any(PackingItem.class))).thenAnswer(inv -> inv.getArgument(0));

        PackingItem toggled = packingItemService.toggleCoche("pack-1");
        assertTrue(toggled.getCoche());
    }

    @Test
    void testSwaggerEndpointsAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.security[0].bearer-jwt").exists())
                .andExpect(jsonPath("$.paths['/destinations'].get.responses['401']").doesNotExist())
                .andExpect(jsonPath("$.paths['/trips/{id}'].get.responses['403']").exists());
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
