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
import tn.esprit.planificateurdevoyage.domain.PackingItem;
import tn.esprit.planificateurdevoyage.service.IPackingItemService;

@Tag(name = "Valise (Packing Items)", description = "Gestion des éléments de la valise selon la météo")
@RestController
@RequestMapping("/packing-items")
@RequiredArgsConstructor
public class PackingItemController {

    private static final String ID_DESC = "Identifiant de l'élément de valise";
    private static final String NOT_FOUND = "Élément introuvable";
    private static final String INVALID = "Données invalides";

    private final IPackingItemService packingItemService;

    @Operation(summary = "Lister les éléments de valise (optionnellement filtrés par voyage)")
    @ApiResponse(responseCode = "200", description = "Liste des éléments de valise")
    @PreAuthorize("hasRole('admin') or (#tripId != null and @tripSecurity.isTripOwner(#tripId, authentication))")
    @GetMapping
    public List<PackingItem> findAll(
            @Parameter(description = "Filtrer par identifiant de voyage")
            @RequestParam(required = false) String tripId) {
        return tripId != null ? packingItemService.findByTripId(tripId) : packingItemService.findAll();
    }

    @Operation(summary = "Consulter un élément de valise")
    @ApiResponse(responseCode = "200", description = "Élément trouvé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isPackingItemOwner(#id, authentication)")
    @GetMapping("/{id}")
    public PackingItem findById(@Parameter(description = ID_DESC) @PathVariable String id) {
        return packingItemService.findById(id);
    }

    @Operation(summary = "Ajouter un élément à la valise")
    @ApiResponse(responseCode = "201", description = "Élément ajouté")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin') or @tripSecurity.canCreatePackingItem(#packingItem, authentication)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PackingItem create(@RequestBody PackingItem packingItem) {
        return packingItemService.create(packingItem);
    }

    @Operation(summary = "Modifier un élément de la valise")
    @ApiResponse(responseCode = "200", description = "Élément modifié")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isPackingItemOwner(#id, authentication)")
    @PutMapping("/{id}")
    public PackingItem update(@Parameter(description = ID_DESC) @PathVariable String id,
                              @RequestBody PackingItem packingItem) {
        return packingItemService.update(id, packingItem);
    }

    @Operation(summary = "Cocher / décocher un élément de la valise")
    @ApiResponse(responseCode = "200", description = "État mis à jour")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isPackingItemOwner(#id, authentication)")
    @PatchMapping("/{id}/toggle")
    public PackingItem toggleCoche(@Parameter(description = ID_DESC) @PathVariable String id) {
        return packingItemService.toggleCoche(id);
    }

    @Operation(summary = "Supprimer un élément de la valise")
    @ApiResponse(responseCode = "204", description = "Élément supprimé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or @tripSecurity.isPackingItemOwner(#id, authentication)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@Parameter(description = ID_DESC) @PathVariable String id) {
        packingItemService.deleteById(id);
    }
}
