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
@RequestMapping("/test/scheduler")
@RequiredArgsConstructor
public class SchedulerTestController {

    private final DepassementSeuilScheduler depassementScheduler;
    private final IndiceManquantScheduler indiceScheduler;

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/depassements-seuil")
    public ResponseEntity<String> testerDepassements() {
        depassementScheduler.alerterDepassements();
        return ResponseEntity.ok(
                "Traitement execute. Verifier les logs."
        );
    }

    @PreAuthorize("hasRole('admin')")
    @PostMapping("/indices-manquants")
    public ResponseEntity<String> testerIndices() {
        indiceScheduler.completerIndices();
        return ResponseEntity.ok(
                "Traitement execute. Verifier les logs."
        );
    }
}