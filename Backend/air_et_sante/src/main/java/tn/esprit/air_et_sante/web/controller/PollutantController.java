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
import tn.esprit.air_et_sante.service.IPollutantService;
import tn.esprit.air_et_sante.web.dto.PollutantDTO;

@Tag(name = "Polluants", description = "Gestion des polluants et de leurs seuils")
@RestController
@RequestMapping("/pollutants")
@RequiredArgsConstructor
public class PollutantController {

    private static final String ID_DESC = "Identifiant du polluant";
    private static final String NOT_FOUND = "Polluant introuvable";
    private static final String INVALID = "Données invalides";

    private final IPollutantService pollutantService;

    @Operation(summary = "Lister les polluants")
    @ApiResponse(responseCode = "200", description = "Liste des polluants")
    @GetMapping
    public ResponseEntity<List<PollutantDTO>> findAll() {
        return ResponseEntity.ok(pollutantService.findAll());
    }

    @Operation(summary = "Consulter un polluant")
    @ApiResponse(responseCode = "200", description = "Polluant trouvé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public ResponseEntity<PollutantDTO> findById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(pollutantService.findById(id));
    }

    @Operation(summary = "Créer un polluant")
    @ApiResponse(responseCode = "201", description = "Polluant créé")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    public ResponseEntity<PollutantDTO> creer(@Valid @RequestBody PollutantDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pollutantService.creer(dto));
    }

    @Operation(summary = "Modifier un polluant")
    @ApiResponse(responseCode = "200", description = "Polluant modifié")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public ResponseEntity<PollutantDTO> update(
            @Parameter(description = ID_DESC) @PathVariable Long id,
            @Valid @RequestBody PollutantDTO dto) {
        return ResponseEntity.ok(pollutantService.update(id, dto));
    }

    @Operation(summary = "Supprimer un polluant",
            description = "Supprime aussi ses relevés et ses conseils santé")
    @ApiResponse(responseCode = "204", description = "Polluant supprimé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        pollutantService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ===================== Query Methods =====================

    @Operation(summary = "Rechercher des polluants par symbole")
    @ApiResponse(responseCode = "200", description = "Liste des polluants")
    @GetMapping("/symbole")
    public ResponseEntity<List<PollutantDTO>> findBySymbole(@RequestParam String symbole) {
        return ResponseEntity.ok(pollutantService.findBySymbole(symbole));
    }
}
