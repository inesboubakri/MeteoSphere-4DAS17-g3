package tn.esprit.ingestion.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.Provider;
import tn.esprit.ingestion.service.IngestionService;
import tn.esprit.ingestion.web.dto.ProviderRequestDTO;
import java.util.List;

@RestController
@RequestMapping("/providers")
@RequiredArgsConstructor
@Tag(name = "Fournisseurs de données", description = "Open-Meteo et OpenWeatherMap, réservés à l'admin")
public class ProviderController {
    private final IngestionService service;
    @Operation(summary = "Lister les fournisseurs")
    @GetMapping public List<Provider> all() { return service.providers(); }
    @Operation(summary = "Ajouter un fournisseur")
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Provider create(@Valid @RequestBody ProviderRequestDTO dto) { return service.createProvider(dto); }
    @Operation(summary = "Modifier un fournisseur")
    @PutMapping("/{id}") public Provider update(@PathVariable String id, @Valid @RequestBody ProviderRequestDTO dto) { return service.updateProvider(id, dto); }
    @Operation(summary = "Supprimer un fournisseur")
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable String id) { service.deleteProvider(id); }
}
