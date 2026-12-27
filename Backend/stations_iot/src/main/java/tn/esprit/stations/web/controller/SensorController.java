package tn.esprit.stations.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.domain.Sensor;
import tn.esprit.stations.service.SensorService;
import tn.esprit.stations.web.dto.SensorRequest;

@RestController
@RequestMapping("/sensors")
@RequiredArgsConstructor
@Tag(name = "Capteurs", description = "Lecture par un utilisateur connecté, gestion par l'admin")
public class SensorController {

    private final SensorService service;

    @GetMapping
    @Operation(summary = "Lister les capteurs, tous ou d'une station")
    public Flux<Sensor> lister(@RequestParam(required = false) String idStation) {
        return service.lister(idStation);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lire un capteur")
    public Mono<Sensor> trouver(@PathVariable String id) {
        return service.trouver(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un capteur (admin). L'unité dépend du type")
    public Mono<Sensor> creer(@Valid @RequestBody SensorRequest request) {
        return service.creer(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un capteur (admin)")
    public Mono<Sensor> modifier(@PathVariable String id, @Valid @RequestBody SensorRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un capteur et ses mesures (admin)")
    public Mono<Void> supprimer(@PathVariable String id) {
        return service.supprimer(id);
    }
}
