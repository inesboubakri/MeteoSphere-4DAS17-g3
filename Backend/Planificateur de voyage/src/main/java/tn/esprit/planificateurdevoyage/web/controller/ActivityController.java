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
import tn.esprit.planificateurdevoyage.domain.Activity;
import tn.esprit.planificateurdevoyage.domain.enums.ActivityType;
import tn.esprit.planificateurdevoyage.service.IActivityService;

@Tag(name = "Activités", description = "Catalogue des activités (intérieur / extérieur)")
@RestController
@RequestMapping("/activities")
@RequiredArgsConstructor
public class ActivityController {

    private static final String ID_DESC = "Identifiant de l'activité";
    private static final String NOT_FOUND = "Activité introuvable";
    private static final String INVALID = "Données invalides";

    private final IActivityService activityService;

    @Operation(summary = "Lister les activités (optionnellement filtrées par type)")
    @ApiResponse(responseCode = "200", description = "Liste des activités")
    @GetMapping
    public List<Activity> findAll(
            @Parameter(description = "Filtrer par type (INTERIEUR, EXTERIEUR)")
            @RequestParam(required = false) ActivityType type) {
        return type != null ? activityService.findByType(type) : activityService.findAll();
    }

    @Operation(summary = "Consulter une activité")
    @ApiResponse(responseCode = "200", description = "Activité trouvée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public Activity findById(@Parameter(description = ID_DESC) @PathVariable String id) {
        return activityService.findById(id);
    }

    @Operation(summary = "Créer une activité")
    @ApiResponse(responseCode = "201", description = "Activité créée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Activity create(@RequestBody Activity activity) {
        return activityService.create(activity);
    }

    @Operation(summary = "Modifier une activité")
    @ApiResponse(responseCode = "200", description = "Activité modifiée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public Activity update(@Parameter(description = ID_DESC) @PathVariable String id,
                           @RequestBody Activity activity) {
        return activityService.update(id, activity);
    }

    @Operation(summary = "Supprimer une activité")
    @ApiResponse(responseCode = "204", description = "Activité supprimée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@Parameter(description = ID_DESC) @PathVariable String id) {
        activityService.deleteById(id);
    }
}
