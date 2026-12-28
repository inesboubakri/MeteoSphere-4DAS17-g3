package tn.esprit.ingestion.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.IngestionError;
import tn.esprit.ingestion.service.IngestionService;
import java.util.List;

@RestController
@RequestMapping("/ingestion-errors")
@RequiredArgsConstructor
@Tag(name = "Erreurs de collecte", description = "Réservées à l'admin")
public class IngestionErrorController {
    private final IngestionService service;
    @Operation(summary = "Lister les erreurs, avec filtres par collecte et par état")
    @GetMapping public List<IngestionError> all(@RequestParam(required = false) String jobId,
                                                @RequestParam(required = false) Boolean traite) {
        return service.errors(jobId, traite);
    }
    @Operation(summary = "Marquer une erreur comme traitée ou non")
    @PatchMapping("/{id}/processed") public IngestionError processed(@PathVariable String id,
                                                                      @RequestParam(defaultValue = "true") boolean value) {
        return service.markErrorProcessed(id, value);
    }
    @Operation(summary = "Supprimer une erreur")
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { service.deleteError(id); }
}
