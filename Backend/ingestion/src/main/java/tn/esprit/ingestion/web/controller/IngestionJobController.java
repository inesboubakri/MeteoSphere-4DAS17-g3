package tn.esprit.ingestion.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.IngestionJob;
import tn.esprit.ingestion.service.IngestionService;
import java.util.List;

@RestController
@RequestMapping("/ingestion-jobs")
@RequiredArgsConstructor
@Tag(name = "Collectes", description = "Historique et lancement, réservés à l'admin")
public class IngestionJobController {
    private final IngestionService service;
    @Operation(summary = "Lister les collectes")
    @GetMapping public List<IngestionJob> all() { return service.jobs(); }
    @Operation(summary = "Lire une collecte")
    @GetMapping("/{id}") public IngestionJob one(@PathVariable String id) { return service.job(id); }
    /** Lance une vraie collecte du fournisseur sur toutes les zones actives. */
    @Operation(summary = "Lancer une collecte sur toutes les zones actives")
    @PostMapping("/launch/{providerId}") @ResponseStatus(HttpStatus.CREATED)
    public IngestionJob launch(@PathVariable String providerId) { return service.launch(providerId); }
    @Operation(summary = "Supprimer une collecte")
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { service.deleteJob(id); }
}
