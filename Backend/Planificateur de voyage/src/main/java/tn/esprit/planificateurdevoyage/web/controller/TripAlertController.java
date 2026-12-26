package tn.esprit.planificateurdevoyage.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.planificateurdevoyage.config.TripSecurity;
import tn.esprit.planificateurdevoyage.domain.TripAlert;
import tn.esprit.planificateurdevoyage.service.ITripAlertService;

/** Chacun ne voit que ses propres alertes : l'utilisateur vient toujours du token. */
@Tag(name = "Alertes de voyage", description = "Alertes météo affichées dans la cloche du site")
@RestController
@RequestMapping("/trips/alerts")
@RequiredArgsConstructor
public class TripAlertController {

    private final ITripAlertService tripAlertService;
    private final TripSecurity tripSecurity;

    @Operation(summary = "Mes 20 dernières alertes de voyage")
    @GetMapping
    public List<TripAlert> mesAlertes(Authentication authentication) {
        return tripAlertService.findByUserId(tripSecurity.currentUserId(authentication));
    }

    @Operation(summary = "Marquer mes alertes comme lues")
    @PutMapping("/lues")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marquerLues(Authentication authentication) {
        tripAlertService.marquerLues(tripSecurity.currentUserId(authentication));
    }
}
