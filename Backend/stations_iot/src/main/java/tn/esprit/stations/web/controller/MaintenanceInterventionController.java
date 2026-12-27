package tn.esprit.stations.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.domain.MaintenanceIntervention;
import tn.esprit.stations.repository.MaintenanceInterventionRepository;
import tn.esprit.stations.repository.StationRepository;
import tn.esprit.stations.web.dto.InterventionRequest;

/** Simple carnet, sans règle métier : pas de service intermédiaire. */
@RestController
@RequestMapping("/maintenance-interventions")
@RequiredArgsConstructor
@Tag(name = "Interventions de maintenance", description = "Réservées à l'admin")
public class MaintenanceInterventionController {

    private final MaintenanceInterventionRepository interventions;
    private final StationRepository stations;

    @GetMapping
    @Operation(summary = "Lister les interventions")
    public Flux<MaintenanceIntervention> lister() {
        return interventions.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lire une intervention")
    public Mono<MaintenanceIntervention> trouver(@PathVariable String id) {
        return interventions.findById(id)
                .switchIfEmpty(Mono.error(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Intervention introuvable : " + id)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une intervention")
    public Mono<MaintenanceIntervention> creer(@Valid @RequestBody InterventionRequest request) {
        return enregistrer(null, request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une intervention")
    public Mono<MaintenanceIntervention> modifier(@PathVariable String id, @Valid @RequestBody InterventionRequest request) {
        return trouver(id).flatMap(i -> enregistrer(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une intervention")
    public Mono<Void> supprimer(@PathVariable String id) {
        return trouver(id).flatMap(interventions::delete);
    }

    private Mono<MaintenanceIntervention> enregistrer(String id, InterventionRequest r) {
        return stations.findById(r.idStation())
                .switchIfEmpty(Mono.error(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Station introuvable : " + r.idStation())))
                .flatMap(s -> interventions.save(new MaintenanceIntervention(id, r.idStation(), r.type(), r.dateIntervention(),
                        r.description(), r.technicien())));
    }
}
