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
import tn.esprit.planificateurdevoyage.domain.TripStop;
import tn.esprit.planificateurdevoyage.service.ITripStopService;

@Tag(name = "Étapes de Voyage", description = "Gestion des étapes (stops) d'un voyage")
@RestController
@RequestMapping("/trip-stops")
@RequiredArgsConstructor
public class TripStopController {

    private static final String ID_DESC = "Identifiant de l'étape";
    private static final String NOT_FOUND = "Étape introuvable";
    private static final String INVALID = "Données invalides";

    private final ITripStopService tripStopService;

    @Operation(summary = "Lister les étapes (optionnellement filtrées par voyage)")
    @ApiResponse(responseCode = "200", description = "Liste des étapes")
    @PreAuthorize("hasRole('admin') or (#tripId != null and @tripSecurity.isTripOwner(#tripId, authentication))")
    @GetMapping
    public List<TripStop> findAll(
            @Parameter(description = "Filtrer par identifiant de voyage")
            @RequestParam(required = false) String tripId) {
        return tripId != null ? tripStopService.findByTripId(tripId) : tripStopService.findAll();
    }

    @Operation(summary = "Consulter une étape")
    @ApiResponse(responseCode = "200", description = "Étape trouvée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isStopOwner(#id, authentication)")
    @GetMapping("/{id}")
    public TripStop findById(@Parameter(description = ID_DESC) @PathVariable String id) {
        return tripStopService.findById(id);
    }

    @Operation(summary = "Créer une étape")
    @ApiResponse(responseCode = "201", description = "Étape créée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin') or @tripSecurity.canCreateStop(#tripStop, authentication)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripStop create(@RequestBody TripStop tripStop) {
        return tripStopService.create(tripStop);
    }

    @Operation(summary = "Modifier une étape")
    @ApiResponse(responseCode = "200", description = "Étape modifiée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isStopOwner(#id, authentication)")
    @PutMapping("/{id}")
    public TripStop update(@Parameter(description = ID_DESC) @PathVariable String id,
                           @RequestBody TripStop tripStop) {
        return tripStopService.update(id, tripStop);
    }

    @Operation(summary = "Supprimer une étape")
    @ApiResponse(responseCode = "204", description = "Étape supprimée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isStopOwner(#id, authentication)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@Parameter(description = ID_DESC) @PathVariable String id) {
        tripStopService.deleteById(id);
    }
}
