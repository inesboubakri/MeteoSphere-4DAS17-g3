package tn.esprit.planificateurdevoyage;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.TripAlert;
import tn.esprit.planificateurdevoyage.domain.enums.DestinationType;
import tn.esprit.planificateurdevoyage.domain.enums.TripStatus;
import tn.esprit.planificateurdevoyage.repository.IActivityRepository;
import tn.esprit.planificateurdevoyage.repository.IDestinationClimateRepository;
import tn.esprit.planificateurdevoyage.repository.IDestinationRepository;
import tn.esprit.planificateurdevoyage.repository.ITripAlertRepository;
import tn.esprit.planificateurdevoyage.repository.ITripRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de sécurité Keycloak (realm partagé MeteoSphere, claim "roles" en minuscules : user / admin).
 */
@SpringBootTest
class SecurityTests {

    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private IDestinationRepository destinationRepository;
    @MockitoBean private IDestinationClimateRepository climateRepository;
    @MockitoBean private IActivityRepository activityRepository;
    @MockitoBean private ITripRepository tripRepository;
    @MockitoBean private ITripAlertRepository tripAlertRepository;

    @Autowired private WebApplicationContext context;

    private MockMvc mockMvc;
    private Trip tripAmine;
    private Trip tripAutre;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        Destination tunis = Destination.builder().id("d1").nom("Tunis").pays("Tunisie").type(DestinationType.VILLE).build();
        when(destinationRepository.findAll()).thenReturn(List.of(tunis));
        when(destinationRepository.save(any(Destination.class))).thenAnswer(inv -> inv.getArgument(0));
        when(climateRepository.findAll()).thenReturn(List.of());
        when(activityRepository.findAll()).thenReturn(List.of());

        tripAmine = Trip.builder()
                .id("trip-amine").userId("2").titre("Voyage d'Amine")
                .dateDebut(LocalDate.of(2026, 12, 26)).dateFin(LocalDate.of(2026, 12, 30))
                .statut(TripStatus.PLANIFIE).build();
        tripAutre = Trip.builder()
                .id("trip-autre").userId("99").titre("Voyage autre utilisateur")
                .dateDebut(LocalDate.of(2026, 12, 26)).dateFin(LocalDate.of(2026, 12, 30))
                .statut(TripStatus.PLANIFIE).build();

        when(tripRepository.findById("trip-amine")).thenReturn(Optional.of(tripAmine));
        when(tripRepository.findById("trip-autre")).thenReturn(Optional.of(tripAutre));
        when(tripRepository.findByUserId("2")).thenReturn(List.of(tripAmine));
        when(tripRepository.findAll()).thenReturn(List.of(tripAmine, tripAutre));
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor tokenUser(long userId) {
        return jwt()
                .jwt(j -> j.claim("userId", userId).claim("roles", List.of("user")))
                .authorities(new SimpleGrantedAuthority("ROLE_user"));
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor tokenAdmin(long userId) {
        return jwt()
                .jwt(j -> j.claim("userId", userId).claim("roles", List.of("admin")))
                .authorities(new SimpleGrantedAuthority("ROLE_admin"));
    }

    @Test
    void donneesPubliquesLisiblesSansToken() throws Exception {
        mockMvc.perform(get("/destinations")).andExpect(status().isOk());
        mockMvc.perform(get("/destination-climates")).andExpect(status().isOk());
        mockMvc.perform(get("/activities")).andExpect(status().isOk());
    }

    @Test
    void routesProtegeesRefusentSansToken() throws Exception {
        mockMvc.perform(get("/trips")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/destinations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Sousse\",\"pays\":\"Tunisie\",\"type\":\"PLAGE\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleUserNePeutPasGererLeCatalogue() throws Exception {
        mockMvc.perform(post("/destinations").with(tokenUser(2L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Sousse\",\"pays\":\"Tunisie\",\"type\":\"PLAGE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void chacunVoitSeulementSesAlertes() throws Exception {
        when(tripAlertRepository.findTop20ByUserIdOrderByDateDesc("2"))
                .thenReturn(List.of(TripAlert.builder().id("a1").userId("2").message("Vent fort").build()));
        mockMvc.perform(get("/trips/alerts")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/trips/alerts").with(tokenUser(2L))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].message").value("Vent fort"));
        mockMvc.perform(get("/trips/alerts").with(tokenUser(3L))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(put("/trips/alerts/lues").with(tokenUser(2L))).andExpect(status().isNoContent());
        verify(tripAlertRepository).findByUserIdAndLueFalse("2");
    }

    @Test
    void roleUserVoitUniquementSesPropresVoyages() throws Exception {
        mockMvc.perform(get("/trips").with(tokenUser(2L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("trip-amine"));

        mockMvc.perform(get("/trips/trip-amine").with(tokenUser(2L))).andExpect(status().isOk());
        mockMvc.perform(get("/trips/trip-autre").with(tokenUser(2L))).andExpect(status().isForbidden());
    }

    @Test
    void roleAdminAccedeAuCatalogueEtATousLesVoyages() throws Exception {
        mockMvc.perform(post("/destinations").with(tokenAdmin(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Sousse\",\"pays\":\"Tunisie\",\"type\":\"PLAGE\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/trips").with(tokenAdmin(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/trips/trip-autre").with(tokenAdmin(1L))).andExpect(status().isOk());
    }
}
