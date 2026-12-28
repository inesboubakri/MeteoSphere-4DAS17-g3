package tn.esprit.ingestion.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.MonitoredZone;
import tn.esprit.ingestion.service.IngestionService;
import tn.esprit.ingestion.web.dto.MonitoredZoneRequestDTO;
import java.util.List;

@RestController
@RequestMapping("/monitored-zones")
@RequiredArgsConstructor
@Tag(name = "Zones surveillées", description = "Lecture par un utilisateur connecté, gestion par l'admin")
public class MonitoredZoneController {
    private final IngestionService service;
    @Operation(summary = "Lister les zones surveillées")
    @GetMapping public List<MonitoredZone> all() { return service.zones(); }
    /** Vérifie qu'une zone est surveillée. TUN-01 désigne la zone TUN. */
    @Operation(summary = "Vérifier qu'une zone est surveillée (TUN-01 désigne TUN)")
    @GetMapping("/{id}") public MonitoredZone one(@PathVariable String id) { return service.zone(id); }
    @Operation(summary = "Ajouter une zone")
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public MonitoredZone create(@Valid @RequestBody MonitoredZoneRequestDTO dto) { return service.createZone(dto); }
    @Operation(summary = "Modifier une zone")
    @PutMapping("/{id}") public MonitoredZone update(@PathVariable String id, @Valid @RequestBody MonitoredZoneRequestDTO dto) { return service.updateZone(id, dto); }
    @Operation(summary = "Supprimer une zone")
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable String id) { service.deleteZone(id); }
}
