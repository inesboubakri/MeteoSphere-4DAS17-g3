package tn.esprit.air_et_sante.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;
import tn.esprit.air_et_sante.service.IPollutionSourceService;
import tn.esprit.air_et_sante.web.dto.PollutionSourceDTO;

@Tag(name = "Sources de pollution", description = "Gestion des sources de pollution")
@RestController
@RequestMapping("/pollution-sources")
@RequiredArgsConstructor
public class PollutionSourceController {

    private static final String ID_DESC = "Identifiant de la source";
    private static final String NOT_FOUND = "Source de pollution introuvable";
    private static final String INVALID = "Données invalides";

    private final IPollutionSourceService pollutionSourceService;

    @Operation(summary = "Lister les sources de pollution")
    @ApiResponse(responseCode = "200", description = "Liste des sources de pollution")
    @GetMapping
    public ResponseEntity<List<PollutionSourceDTO>> findAll() {
        return ResponseEntity.ok(pollutionSourceService.findAll());
    }

    @Operation(summary = "Consulter une source de pollution")
    @ApiResponse(responseCode = "200", description = "Source de pollution trouvée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public ResponseEntity<PollutionSourceDTO> findById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(pollutionSourceService.findById(id));
    }

    @Operation(summary = "Créer une source de pollution")
    @ApiResponse(responseCode = "201", description = "Source de pollution créée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = "Zone ou polluant introuvable")
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    public ResponseEntity<PollutionSourceDTO> creer(@Valid @RequestBody PollutionSourceDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pollutionSourceService.creer(dto));
    }

    @Operation(summary = "Modifier une source de pollution")
    @ApiResponse(responseCode = "200", description = "Source de pollution modifiée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public ResponseEntity<PollutionSourceDTO> update(
            @Parameter(description = ID_DESC) @PathVariable Long id,
            @Valid @RequestBody PollutionSourceDTO dto) {
        return ResponseEntity.ok(pollutionSourceService.update(id, dto));
    }

    @Operation(summary = "Supprimer une source de pollution")
    @ApiResponse(responseCode = "204", description = "Source de pollution supprimée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        pollutionSourceService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ===================== Affectation / désaffectation =====================

    @Operation(summary = "Affecter une source à une zone")
    @ApiResponse(responseCode = "204", description = "Source affectée")
    @ApiResponse(responseCode = "404", description = "Source ou zone introuvable")
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{sourceId}/affecter-zone/{zoneId}")
    public ResponseEntity<Void> affecterSourceAZone(
            @Parameter(description = ID_DESC) @PathVariable Long sourceId,
            @Parameter(description = "Identifiant de la zone") @PathVariable Long zoneId) {
        pollutionSourceService.affecterSourceAZone(sourceId, zoneId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Désaffecter une source de sa zone")
    @ApiResponse(responseCode = "204", description = "Source désaffectée")
    @ApiResponse(responseCode = "400", description = "La source n'est rattachée à aucune zone")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{sourceId}/desaffecter-zone")
    public ResponseEntity<Void> desaffecterSourceDeZone(@Parameter(description = ID_DESC) @PathVariable Long sourceId) {
        pollutionSourceService.desaffecterSourceDeZone(sourceId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Ajouter un polluant émis par une source")
    @ApiResponse(responseCode = "204", description = "Polluant ajouté")
    @ApiResponse(responseCode = "400", description = "Polluant déjà rattaché")
    @ApiResponse(responseCode = "404", description = "Source ou polluant introuvable")
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{sourceId}/affecter-polluant/{pollutantId}")
    public ResponseEntity<Void> affecterPolluantASource(
            @Parameter(description = ID_DESC) @PathVariable Long sourceId,
            @Parameter(description = "Identifiant du polluant") @PathVariable Long pollutantId) {
        pollutionSourceService.affecterPolluantASource(sourceId, pollutantId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Retirer un polluant d'une source")
    @ApiResponse(responseCode = "204", description = "Polluant retiré")
    @ApiResponse(responseCode = "400", description = "Polluant non rattaché")
    @ApiResponse(responseCode = "404", description = "Source ou polluant introuvable")
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{sourceId}/desaffecter-polluant/{pollutantId}")
    public ResponseEntity<Void> desaffecterPolluantDeSource(
            @Parameter(description = ID_DESC) @PathVariable Long sourceId,
            @Parameter(description = "Identifiant du polluant") @PathVariable Long pollutantId) {
        pollutionSourceService.desaffecterPolluantDeSource(sourceId, pollutantId);
        return ResponseEntity.noContent().build();
    }

    // ===================== Query Methods =====================

    @Operation(summary = "Sources d'une zone")
    @ApiResponse(responseCode = "200", description = "Liste des sources de la zone")
    @GetMapping("/zone/{zoneId}")
    public ResponseEntity<List<PollutionSourceDTO>> findByZone(
            @Parameter(description = "Identifiant de la zone") @PathVariable Long zoneId) {
        return ResponseEntity.ok(pollutionSourceService.findByZone(zoneId));
    }

    @Operation(summary = "Sources d'un type donné")
    @ApiResponse(responseCode = "200", description = "Liste des sources")
    @GetMapping("/type")
    public ResponseEntity<List<PollutionSourceDTO>> findByType(@RequestParam TypeSourcePollution type) {
        return ResponseEntity.ok(pollutionSourceService.findByType(type));
    }

    @Operation(summary = "Sources qui émettent un polluant")
    @ApiResponse(responseCode = "200", description = "Liste des sources")
    @GetMapping("/polluant/{pollutantId}")
    public ResponseEntity<List<PollutionSourceDTO>> findByPollutant(
            @Parameter(description = "Identifiant du polluant") @PathVariable Long pollutantId) {
        return ResponseEntity.ok(pollutionSourceService.findByPollutant(pollutantId));
    }
}
