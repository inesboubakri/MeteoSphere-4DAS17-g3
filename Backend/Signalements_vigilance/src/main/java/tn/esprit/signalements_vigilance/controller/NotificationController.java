package tn.esprit.signalements_vigilance.controller;

import org.springframework.security.core.Authentication;
import tn.esprit.signalements_vigilance.security.Acces;
import tn.esprit.signalements_vigilance.dto.NotificationEvent;
import tn.esprit.signalements_vigilance.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@Tag(name = "Notifications", description = "Journal des notifications envoyees (changement de vigilance, signalement grave valide)")
public class NotificationController {

    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    @Operation(summary = "Mes dernieres notifications", description = "Un admin peut lire celles des autres avec userId.")
    public List<NotificationEvent> recent(@RequestParam(required = false) Long userId,
                                          @RequestParam(defaultValue = "50") int limit,
                                          Authentication authentication) {
        Long moi = Acces.userId(authentication);
        return notifications.recent(userId != null && Acces.isAdmin(authentication) ? userId : moi, limit);
    }

    @PutMapping("/lues")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marquer mes notifications comme lues")
    public void marquerLues(Authentication authentication) {
        notifications.marquerLues(Acces.userId(authentication));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Vider le journal (utile pour les demonstrations)")
    public void clear() {
        notifications.clear();
    }
}
