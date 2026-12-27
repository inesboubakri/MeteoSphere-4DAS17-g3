package tn.esprit.ingestion.web.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.MonitoredZone;
import tn.esprit.ingestion.service.IngestionService;
import tn.esprit.ingestion.web.dto.MonitoredZoneRequestDTO;
import java.util.List;

@RestController
@RequestMapping("/monitored-zones")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','ADMINISTRATEUR')")
public class MonitoredZoneController {
    private final IngestionService service;
    @GetMapping public List<MonitoredZone> all() { return service.zones(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public MonitoredZone create(@Valid @RequestBody MonitoredZoneRequestDTO dto) { return service.createZone(dto); }
    @PutMapping("/{id}") public MonitoredZone update(@PathVariable String id, @Valid @RequestBody MonitoredZoneRequestDTO dto) { return service.updateZone(id, dto); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable String id) { service.deleteZone(id); }
}
