package tn.esprit.stations.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tn.esprit.stations.domain.Measurement;
import tn.esprit.stations.service.MeasurementService;
import tn.esprit.stations.web.dto.*;

import java.time.Instant;

@RestController
@RequestMapping("/measurements")
@RequiredArgsConstructor
@Tag(name = "Mesures", description = "Envoyées par les capteurs, lues par un utilisateur connecté, corrigées par l'admin")
public class MeasurementController {

    private final MeasurementService service;

    @GetMapping
    @Operation(summary = "Les 500 dernières mesures, avec filtres par capteur, station et date de début")
    public Flux<Measurement> lister(@RequestParam(required = false) String idSensor, @RequestParam(required = false) String idStation,
                                    @RequestParam(required = false) Instant depuis) {
        return service.lister(idSensor, idStation, depuis);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envoyer une mesure (capteur ou admin). Une mesure valide part dans measurement.received")
    public Mono<Measurement> recevoir(@Valid @RequestBody MeasurementRequest request) {
        return service.recevoir(request, null);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Corriger la valeur d'une mesure (admin)")
    public Mono<Measurement> corriger(@PathVariable String id, @Valid @RequestBody CorrectionRequest request) {
        return service.corriger(id, request.valeur());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une mesure (admin)")
    public Mono<Void> supprimer(@PathVariable String id) {
        return service.supprimer(id);
    }
}
