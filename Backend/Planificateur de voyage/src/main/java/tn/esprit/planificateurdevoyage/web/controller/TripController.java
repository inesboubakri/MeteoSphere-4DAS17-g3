package tn.esprit.planificateurdevoyage.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.planificateurdevoyage.config.TripSecurity;
import tn.esprit.planificateurdevoyage.domain.PackingItem;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.TripStop;
import tn.esprit.planificateurdevoyage.domain.enums.TripStatus;
import tn.esprit.planificateurdevoyage.service.IPackingItemService;
import tn.esprit.planificateurdevoyage.service.ITripService;
import tn.esprit.planificateurdevoyage.service.ITripStopService;
import tn.esprit.planificateurdevoyage.service.ITripWeatherService;
import tn.esprit.planificateurdevoyage.web.dto.ForecastDto;
import tn.esprit.planificateurdevoyage.web.dto.ShelterDto;
import tn.esprit.planificateurdevoyage.web.dto.TripWeatherEvaluation;

@Tag(name = "Voyages", description = "Gestion des voyages des utilisateurs")
@RestController
@RequestMapping("/trips")
@RequiredArgsConstructor
public class TripController {

    private static final String ID_DESC = "Identifiant du voyage";
    private static final String NOT_FOUND = "Voyage introuvable";
    private static final String INVALID = "Données invalides";

    private final ITripService tripService;
    private final ITripStopService tripStopService;
    private final IPackingItemService packingItemService;
    private final ITripWeatherService tripWeatherService;
    private final TripSecurity tripSecurity;

    @Operation(summary = "Lister les voyages (tous pour ADMIN, les siens pour USER)")
    @ApiResponse(responseCode = "200", description = "Liste des voyages")
    @PreAuthorize("hasRole('admin') or #userId == null or @tripSecurity.isCurrentUser(#userId, authentication)")
    @GetMapping
    public List<Trip> findAll(
            @Parameter(description = "Filtrer par identifiant utilisateur") @RequestParam(required = false) String userId,
            @Parameter(description = "Filtrer par statut") @RequestParam(required = false) TripStatus statut,
            Authentication authentication) {
        if (!tripSecurity.isAdmin(authentication)) {
            String currentId = tripSecurity.currentUserId(authentication);
            List<Trip> own = tripService.findByUserId(currentId);
            return statut != null ? own.stream().filter(t -> t.getStatut() == statut).toList() : own;
        }
        if (userId != null) {
            return tripService.findByUserId(userId);
        }
        if (statut != null) {
            return tripService.findByStatut(statut);
        }
        return tripService.findAll();
    }

    @Operation(summary = "Consulter un voyage")
    @ApiResponse(responseCode = "200", description = "Voyage trouvé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @GetMapping("/{id}")
    public Trip findById(@Parameter(description = ID_DESC) @PathVariable String id) {
        return tripService.findById(id);
    }

    @Operation(summary = "Lister les étapes d'un voyage")
    @ApiResponse(responseCode = "200", description = "Liste des étapes du voyage")
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @GetMapping("/{id}/stops")
    public List<TripStop> getStops(@Parameter(description = ID_DESC) @PathVariable String id) {
        tripService.findById(id);
        return tripStopService.findByTripId(id);
    }

    @Operation(summary = "Consulter la valise conseillée d'un voyage")
    @ApiResponse(responseCode = "200", description = "Liste des éléments de valise")
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @GetMapping("/{id}/packing-list")
    public List<PackingItem> getPackingList(@Parameter(description = ID_DESC) @PathVariable String id) {
        tripService.findById(id);
        return packingItemService.findByTripId(id);
    }

    @Operation(summary = "Récupérer la météo prévue pour les étapes du voyage (OpenFeign -> PREVISION)")
    @ApiResponse(responseCode = "200", description = "Prévisions correspondant au voyage")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @ApiResponse(responseCode = "502", description = "Réponse distante illisible")
    @ApiResponse(responseCode = "503", description = "Service Prévisions indisponible")
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @GetMapping("/{id}/weather")
    public List<ForecastDto> getWeather(@Parameter(description = ID_DESC) @PathVariable String id) {
        return tripWeatherService.getTripWeather(id);
    }

    @Operation(summary = "Trouver les abris ouverts proches des étapes du voyage (OpenFeign -> REFUGES)")
    @ApiResponse(responseCode = "200", description = "Abris proches trouvés")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @ApiResponse(responseCode = "502", description = "Réponse distante illisible")
    @ApiResponse(responseCode = "503", description = "Service Refuges indisponible")
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @GetMapping("/{id}/nearby-shelters")
    public List<ShelterDto> getNearbyShelters(
            @Parameter(description = ID_DESC) @PathVariable String id,
            @Parameter(description = "Rayon de recherche en km") @RequestParam(defaultValue = "25") double maxDistanceKm) {
        return tripWeatherService.getNearbyShelters(id, maxDistanceKm);
    }

    @Operation(summary = "Générer automatiquement la valise selon la météo, le climat et les destinations")
    @ApiResponse(responseCode = "201", description = "Éléments ajoutés à la valise")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @PostMapping("/{id}/generate-packing-list")
    @ResponseStatus(HttpStatus.CREATED)
    public List<PackingItem> generatePackingList(@Parameter(description = ID_DESC) @PathVariable String id) {
        return tripWeatherService.generatePackingList(id);
    }

    @Operation(summary = "Évaluer la météo du voyage, activer le Plan B pluie et publier une alerte RabbitMQ si besoin")
    @ApiResponse(responseCode = "200", description = "Évaluation météo effectuée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @ApiResponse(responseCode = "503", description = "Service Prévisions indisponible")
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @PostMapping("/{id}/evaluate-weather")
    public TripWeatherEvaluation evaluateWeather(@Parameter(description = ID_DESC) @PathVariable String id) {
        return tripWeatherService.evaluateTripWeather(id);
    }

    @Operation(summary = "Créer un voyage")
    @ApiResponse(responseCode = "201", description = "Voyage créé")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin') or @tripSecurity.canCreateTrip(#trip, authentication)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Trip create(@RequestBody Trip trip, Authentication authentication) {
        if (trip.getUserId() == null || trip.getUserId().isBlank()) {
            trip.setUserId(tripSecurity.currentUserId(authentication));
        }
        return tripService.create(trip);
    }

    @Operation(summary = "Modifier un voyage")
    @ApiResponse(responseCode = "200", description = "Voyage modifié")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @PutMapping("/{id}")
    public Trip update(@Parameter(description = ID_DESC) @PathVariable String id,
                       @RequestBody Trip trip) {
        return tripService.update(id, trip);
    }

    @Operation(summary = "Supprimer un voyage")
    @ApiResponse(responseCode = "204", description = "Voyage supprimé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripOwner(#id, authentication)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@Parameter(description = ID_DESC) @PathVariable String id) {
        tripService.deleteById(id);
    }
}
