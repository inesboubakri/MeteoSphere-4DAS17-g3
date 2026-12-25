package tn.esprit.air_et_sante.web.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.air_et_sante.scheduler.DepassementSeuilScheduler;
import tn.esprit.air_et_sante.scheduler.IndiceManquantScheduler;

@RestController
@Profile("dev")
// Deuxième adresse : elle passe par la route /api/air-readings/** déjà présente dans le Gateway
@RequestMapping({"/test/scheduler", "/air-readings/scheduler"})
@RequiredArgsConstructor
public class SchedulerTestController {

    private final DepassementSeuilScheduler depassementScheduler;
    private final IndiceManquantScheduler indiceScheduler;

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/depassements-seuil")
    public ResponseEntity<String> testerDepassements() {
        int total = depassementScheduler.alerterDepassements();
        return ResponseEntity.ok(total + " dépassement(s) de seuil sur les dernières 24 heures.");
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/indices-manquants")
    public ResponseEntity<String> testerIndices() {
        int total = indiceScheduler.completerIndices();
        return ResponseEntity.ok(total + " indice(s) manquant(s) calculé(s).");
    }
}