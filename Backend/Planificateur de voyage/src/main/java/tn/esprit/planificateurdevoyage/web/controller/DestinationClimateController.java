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
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;
import tn.esprit.planificateurdevoyage.service.IDestinationClimateService;

@Tag(name = "Climats des Destinations", description = "Gestion du climat mensuel moyen par destination")
@RestController
@RequestMapping("/destination-climates")
@RequiredArgsConstructor
public class DestinationClimateController {

    private static final String ID_DESC = "Identifiant du climat de destination";
    private static final String NOT_FOUND = "Climat introuvable";
    private static final String INVALID = "Données invalides";

    private final IDestinationClimateService climateService;

    @Operation(summary = "Lister les climats (optionnellement filtrés par destination)")
    @ApiResponse(responseCode = "200", description = "Liste des climats")
    @GetMapping
    public List<DestinationClimate> findAll(
            @Parameter(description = "Filtrer par identifiant de destination")
            @RequestParam(required = false) String destinationId) {
        return destinationId != null
                ? climateService.findByDestinationId(destinationId)
                : climateService.findAll();
    }

    @Operation(summary = "Consulter un climat par identifiant")
    @ApiResponse(responseCode = "200", description = "Climat trouvé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public DestinationClimate findById(@Parameter(description = ID_DESC) @PathVariable String id) {
        return climateService.findById(id);
    }

    @Operation(summary = "Créer une fiche climat mensuelle")
    @ApiResponse(responseCode = "201", description = "Climat créé")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DestinationClimate create(@RequestBody DestinationClimate climate) {
        return climateService.create(climate);
    }

    @Operation(summary = "Modifier une fiche climat mensuelle")
    @ApiResponse(responseCode = "200", description = "Climat modifié")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public DestinationClimate update(@Parameter(description = ID_DESC) @PathVariable String id,
                                     @RequestBody DestinationClimate climate) {
        return climateService.update(id, climate);
    }

    @Operation(summary = "Supprimer une fiche climat mensuelle")
    @ApiResponse(responseCode = "204", description = "Climat supprimé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@Parameter(description = ID_DESC) @PathVariable String id) {
        climateService.deleteById(id);
    }
}
