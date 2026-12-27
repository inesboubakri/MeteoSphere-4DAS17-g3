package tn.esprit.ingestion.web.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.Provider;
import tn.esprit.ingestion.service.IngestionService;
import tn.esprit.ingestion.web.dto.ProviderRequestDTO;
import java.util.List;

@RestController
@RequestMapping("/providers")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','ADMINISTRATEUR')")
public class ProviderController {
    private final IngestionService service;
    @GetMapping public List<Provider> all() { return service.providers(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Provider create(@Valid @RequestBody ProviderRequestDTO dto) { return service.createProvider(dto); }
    @PutMapping("/{id}") public Provider update(@PathVariable String id, @Valid @RequestBody ProviderRequestDTO dto) { return service.updateProvider(id, dto); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable String id) { service.deleteProvider(id); }
}
