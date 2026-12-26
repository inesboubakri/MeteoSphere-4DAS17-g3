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
import tn.esprit.planificateurdevoyage.domain.Destination;
import tn.esprit.planificateurdevoyage.domain.DestinationClimate;
import tn.esprit.planificateurdevoyage.domain.enums.DestinationType;
import tn.esprit.planificateurdevoyage.service.IDestinationService;

@Tag(name = "Destinations", description = "Catalogue des destinations et meilleure période pour voyager")
@RestController
@RequestMapping("/destinations")
@RequiredArgsConstructor
public class DestinationController {

    private static final String ID_DESC = "Identifiant de la destination";
    private static final String NOT_FOUND = "Destination introuvable";
    private static final String INVALID = "Données invalides";

    private final IDestinationService destinationService;

    @Operation(summary = "Lister les destinations (optionnellement filtrées par type)")
    @ApiResponse(responseCode = "200", description = "Liste des destinations")
    @GetMapping
    public List<Destination> findAll(
            @Parameter(description = "Filtrer par type (PLAGE, DESERT, MONTAGNE, VILLE)")
            @RequestParam(required = false) DestinationType type) {
        return type != null ? destinationService.findByType(type) : destinationService.findAll();
    }

    @Operation(summary = "Consulter une destination")
    @ApiResponse(responseCode = "200", description = "Destination trouvée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public Destination findById(@Parameter(description = ID_DESC) @PathVariable String id) {
        return destinationService.findById(id);
    }

    @Operation(summary = "Meilleure période pour visiter une destination (classée par score saisonnier)")
    @ApiResponse(responseCode = "200", description = "Climat mensuel trié par meilleur score")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}/best-period")
    public List<DestinationClimate> getBestPeriod(@Parameter(description = ID_DESC) @PathVariable String id) {
        return destinationService.getBestPeriod(id);
    }

    @Operation(summary = "Créer une destination")
    @ApiResponse(responseCode = "201", description = "Destination créée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Destination create(@RequestBody Destination destination) {
        return destinationService.create(destination);
    }

    @Operation(summary = "Modifier une destination")
    @ApiResponse(responseCode = "200", description = "Destination modifiée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public Destination update(@Parameter(description = ID_DESC) @PathVariable String id,
                              @RequestBody Destination destination) {
        return destinationService.update(id, destination);
    }

    @Operation(summary = "Supprimer une destination")
    @ApiResponse(responseCode = "204", description = "Destination supprimée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@Parameter(description = ID_DESC) @PathVariable String id) {
        destinationService.deleteById(id);
    }
}
