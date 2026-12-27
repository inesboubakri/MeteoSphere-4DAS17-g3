
package tn.esprit.ingestion.web.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.ingestion.domain.RawObservation;
import tn.esprit.ingestion.exception.BadRequestException;
import tn.esprit.ingestion.service.IngestionService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/raw-observations")
@RequiredArgsConstructor
public class RawObservationController {

    private final IngestionService service;

    /** Consultation des observations récentes. */
    @GetMapping("/latest")
    @PreAuthorize("hasAnyRole('USER','ADMIN','ADMINISTRATEUR')")
    public List<RawObservation> latest() {
        return service.latestObservations();
    }

    /** Consultation des observations d'une zone. */
    @GetMapping("/zone/{zoneId}")
    public List<RawObservation> observationsByZone(
            @PathVariable String zoneId) {

        if (zoneId == null || zoneId.isBlank()) {
            throw new BadRequestException("Le zoneId est obligatoire.");
        }

        return service.observations(zoneId, null);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ADMINISTRATEUR')")
    public List<RawObservation> all(
            @RequestParam(required = false) String zoneId,
            @RequestParam(required = false) String jobId) {

        return service.observations(zoneId, jobId);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ADMINISTRATEUR')")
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

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','ADMINISTRATEUR')")
    public void delete(@PathVariable String id) {
        service.deleteObservation(id);
    }
}

