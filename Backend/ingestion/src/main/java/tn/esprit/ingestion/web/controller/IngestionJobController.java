package tn.esprit.ingestion.web.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.IngestionJob;
import tn.esprit.ingestion.service.IngestionService;
import java.util.List;

@RestController
@RequestMapping("/ingestion-jobs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','ADMINISTRATEUR')")
public class IngestionJobController {
    private final IngestionService service;
    @GetMapping public List<IngestionJob> all() { return service.jobs(); }
    @GetMapping("/{id}") public IngestionJob one(@PathVariable String id) { return service.job(id); }
    /** Lance une vraie collecte du fournisseur sur toutes les zones actives. */
    @PostMapping("/launch/{providerId}") @ResponseStatus(HttpStatus.CREATED)
    public IngestionJob launch(@PathVariable String providerId) { return service.launch(providerId); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { service.deleteJob(id); }
}
