package tn.esprit.air_et_sante.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.service.IAlerteService;
import tn.esprit.air_et_sante.web.dto.AbonnementDTO;
import tn.esprit.air_et_sante.web.dto.AlerteHistoriqueDTO;
import tn.esprit.air_et_sante.web.dto.NotificationDTO;

@Tag(name = "Alertes", description = "Abonnements, notifications et suivi des emails")
@RestController
@RequestMapping("/air-alerts")
@RequiredArgsConstructor
public class AlerteController {

    private final IAlerteService alerteService;

    @Operation(summary = "Zones pour lesquelles je suis alerté")
    @GetMapping("/abonnements")
    public ResponseEntity<List<AbonnementDTO>> mesAbonnements() {
        return ResponseEntity.ok(alerteService.mesAbonnements());
    }

    @Operation(summary = "M'alerter pour une zone")
    @PutMapping("/abonnements/{zoneId}")
    public ResponseEntity<AbonnementDTO> abonner(@PathVariable Long zoneId) {
        return ResponseEntity.ok(alerteService.abonner(zoneId));
    }

    @Operation(summary = "Ne plus m'alerter pour une zone")
    @DeleteMapping("/abonnements/{zoneId}")
    public ResponseEntity<Void> desabonner(@PathVariable Long zoneId) {
        alerteService.desabonner(zoneId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Se désabonner depuis le lien de l'email", description = "Sans connexion : le jeton suffit")
    @PostMapping("/desabonnement")
    public ResponseEntity<Void> desabonnerParJeton(@RequestParam String jeton) {
        alerteService.desabonnerParJeton(jeton);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Mes vingt dernières notifications")
    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationDTO>> mesNotifications() {
        return ResponseEntity.ok(alerteService.mesNotifications());
    }

    @Operation(summary = "Marquer mes notifications comme lues")
    @PutMapping("/notifications/lues")
    public ResponseEntity<Void> marquerLues() {
        alerteService.marquerLues();
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Historique des emails d'alerte")
    @PreAuthorize("hasRole('admin')")
    @GetMapping("/historique")
    public ResponseEntity<List<AlerteHistoriqueDTO>> historique() {
        return ResponseEntity.ok(alerteService.historique());
    }

    @Operation(summary = "Renvoyer une alerte en échec")
    @PreAuthorize("hasRole('admin')")
    @PostMapping("/{id}/renvoyer")
    public ResponseEntity<Void> renvoyer(@PathVariable Long id) {
        alerteService.renvoyer(id);
        return ResponseEntity.noContent().build();
    }
}
