package tn.esprit.ingestion.web.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.IngestionError;
import tn.esprit.ingestion.service.IngestionService;
import java.util.List;

@RestController
@RequestMapping("/ingestion-errors")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','ADMINISTRATEUR')")
public class IngestionErrorController {
    private final IngestionService service;
    @GetMapping public List<IngestionError> all(@RequestParam(required = false) String jobId,
                                                @RequestParam(required = false) Boolean traite) {
        return service.errors(jobId, traite);
    }
    @PatchMapping("/{id}/processed") public IngestionError processed(@PathVariable String id,
                                                                      @RequestParam(defaultValue = "true") boolean value) {
        return service.markErrorProcessed(id, value);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { service.deleteError(id); }
}
