package tn.esprit.planificateurdevoyage.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.planificateurdevoyage.domain.TripActivity;
import tn.esprit.planificateurdevoyage.service.ITripActivityService;

@Tag(name = "Activités Planifiées", description = "Gestion des activités planifiées par étape avec alternative pluie")
@RestController
@RequestMapping("/trip-activities")
@RequiredArgsConstructor
public class TripActivityController {

    private static final String ID_DESC = "Identifiant de l'activité planifiée";
    private static final String NOT_FOUND = "Activité planifiée introuvable";
    private static final String INVALID = "Données invalides";

    private final ITripActivityService tripActivityService;

    @Operation(summary = "Lister les activités planifiées (optionnellement filtrées par étape)")
    @ApiResponse(responseCode = "200", description = "Liste des activités planifiées")
    @PreAuthorize("hasRole('admin') or (#stopId != null and @tripSecurity.isStopOwner(#stopId, authentication))")
    @GetMapping
    public List<TripActivity> findAll(
            @Parameter(description = "Filtrer par identifiant d'étape")
            @RequestParam(required = false) String stopId) {
        return stopId != null ? tripActivityService.findByStopId(stopId) : tripActivityService.findAll();
    }

    @Operation(summary = "Consulter une activité planifiée")
    @ApiResponse(responseCode = "200", description = "Activité planifiée trouvée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripActivityOwner(#id, authentication)")
    @GetMapping("/{id}")
    public TripActivity findById(@Parameter(description = ID_DESC) @PathVariable String id) {
        return tripActivityService.findById(id);
    }

    @Operation(summary = "Créer une activité planifiée")
    @ApiResponse(responseCode = "201", description = "Activité planifiée créée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin') or @tripSecurity.canCreateTripActivity(#tripActivity, authentication)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripActivity create(@RequestBody TripActivity tripActivity) {
        return tripActivityService.create(tripActivity);
    }

    @Operation(summary = "Modifier une activité planifiée")
    @ApiResponse(responseCode = "200", description = "Activité planifiée modifiée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripActivityOwner(#id, authentication)")
    @PutMapping("/{id}")
    public TripActivity update(@Parameter(description = ID_DESC) @PathVariable String id,
                               @RequestBody TripActivity tripActivity) {
        return tripActivityService.update(id, tripActivity);
    }

    @Operation(summary = "Supprimer une activité planifiée")
    @ApiResponse(responseCode = "204", description = "Activité planifiée supprimée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isTripActivityOwner(#id, authentication)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@Parameter(description = ID_DESC) @PathVariable String id) {
        tripActivityService.deleteById(id);
    }
}
