package tn.esprit.stations.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.domain.*;
import tn.esprit.stations.service.StationService;
import tn.esprit.stations.web.dto.*;

@RestController
@RequestMapping("/stations")
@RequiredArgsConstructor
@Tag(name = "Stations", description = "Lecture publique, gestion par l'admin")
public class StationController {

    private final StationService service;

    @GetMapping
    @Operation(summary = "Lister les stations, avec filtres par zone (TUN) et par statut")
    public Flux<Station> lister(@RequestParam(required = false) String zoneId, @RequestParam(required = false) StatutStation statut) {
        return service.lister(zoneId, statut);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lire une station")
    public Mono<Station> trouver(@PathVariable String id) {
        return service.trouver(id);
    }

    @GetMapping("/{id}/stats")
    @Operation(summary = "Minimum, maximum, moyenne et disponibilité de chaque capteur sur 24 heures")
    public Flux<SensorStats> statistiques(@PathVariable String id) {
        return service.statistiques(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une station (admin). Sa zone est vérifiée auprès d'Ingestion")
    public Mono<Station> creer(@Valid @RequestBody StationRequest request) {
        return service.creer(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une station (admin)")
    public Mono<Station> modifier(@PathVariable String id, @Valid @RequestBody StationRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une station, ses capteurs, ses mesures et ses interventions (admin)")
    public Mono<Void> supprimer(@PathVariable String id) {
        return service.supprimer(id);
    }
}
