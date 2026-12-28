
package tn.esprit.ingestion.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.RawObservation;
import tn.esprit.ingestion.exception.BadRequestException;
import tn.esprit.ingestion.service.IngestionService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/raw-observations")
@RequiredArgsConstructor
@Tag(name = "Observations brutes", description = "Météo mesurée ; les dernières observations sont lisibles par un utilisateur connecté")
public class RawObservationController {

    private final IngestionService service;

    /** Consultation des observations récentes. */
    @Operation(summary = "Les dernières observations de toutes les zones")
    @GetMapping("/latest")
    public List<RawObservation> latest() {
        return service.latestObservations();
    }

    /** Consultation des observations d'une zone. */
    @Operation(summary = "Les observations d'une zone")
    @GetMapping("/zone/{zoneId}")
    public List<RawObservation> observationsByZone(
            @PathVariable String zoneId) {

        if (zoneId == null || zoneId.isBlank()) {
            throw new BadRequestException("Le zoneId est obligatoire.");
        }

        return service.observations(zoneId, null);
    }

    @Operation(summary = "Lister les observations, avec filtres par zone et par collecte")
    @GetMapping
    public List<RawObservation> all(
            @RequestParam(required = false) String zoneId,
            @RequestParam(required = false) String jobId) {

        return service.observations(zoneId, jobId);
    }

    @Operation(summary = "Corriger le contenu d'une observation")
    @PutMapping("/{id}")
    public RawObservation update(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {

        String payload = body.get("payload");

        if (payload == null || payload.isBlank()) {
            throw new BadRequestException(
                    "Le champ payload est obligatoire.");
        }

        return service.updateObservation(id, payload);
    }

    @Operation(summary = "Supprimer une observation")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.deleteObservation(id);
    }
}

