package tn.esprit.signalements_vigilance.previsions;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.esprit.signalements_vigilance.service.Zones;
import tn.esprit.signalements_vigilance.entity.Report;
import tn.esprit.signalements_vigilance.repository.ReportRepository;
import feign.FeignException;
import feign.codec.DecodeException;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Map;

@RestController
public class VerificationController {

    private final ReportRepository reports;
    private final PrevisionClient previsions;

    public VerificationController(ReportRepository reports, PrevisionClient previsions) {
        this.reports = reports;
        this.previsions = previsions;
    }

    @Operation(summary = "Verifier un signalement avec les previsions (OpenFeign)")
    @GetMapping("/reports/{id}/verification")
    public ResponseEntity<Object> verifier(@PathVariable("id") Long id) {
        Report report = reports.findById(id).orElse(null);
        if (report == null) {
            return erreur(HttpStatus.NOT_FOUND, "Signalement introuvable");
        }
        try {
            LocalDateTime maintenant = LocalDateTime.now();
            ForecastDto prevision = previsions.findAll().stream()
                    .filter(f -> "HORAIRE".equals(f.typePrevision()) && f.dateCible() != null)
                    .filter(f -> f.city() != null && report.getZoneId().equals(Zones.code(f.city().zoneId())))
                    .min(Comparator.comparing(
                            (ForecastDto f) -> Duration.between(maintenant, f.dateCible()).abs()))
                    .orElse(null);
            if (prevision == null) {
                return erreur(HttpStatus.NOT_FOUND, "Aucune prevision pour la zone " + report.getZoneId());
            }
            return ResponseEntity.ok(Map.of(
                    "reportId", report.getId(),
                    "type", report.getType(),
                    "resultat", comparer(report, prevision),
                    "prevision", prevision));
        } catch (DecodeException e) {
            return erreur(HttpStatus.BAD_GATEWAY, "Reponse illisible du service Prevision");
        } catch (FeignException | CallNotPermittedException e) {
            return erreur(HttpStatus.SERVICE_UNAVAILABLE, "Service Prevision indisponible");
        }
    }

    private String comparer(Report report, ForecastDto p) {
        return switch (report.getType()) {
            case VENT_FORT -> confirme(p.vitesseVent(), 40);
            case INONDATION -> confirme(p.precipitation(), 5);
            case CANICULE -> confirme(p.temperature(), 35);
            default -> "NON_VERIFIABLE";
        };
    }

    private String confirme(Double valeur, double seuil) {
        if (valeur == null) return "NON_VERIFIABLE";
        return valeur >= seuil ? "CONFIRME" : "NON_CONFIRME";
    }

    private ResponseEntity<Object> erreur(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("status", status.value(), "message", message));
    }
}
