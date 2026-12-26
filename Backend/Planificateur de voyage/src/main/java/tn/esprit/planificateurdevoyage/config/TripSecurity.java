package tn.esprit.planificateurdevoyage.config;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import tn.esprit.planificateurdevoyage.domain.PackingItem;
import tn.esprit.planificateurdevoyage.domain.Trip;
import tn.esprit.planificateurdevoyage.domain.TripActivity;
import tn.esprit.planificateurdevoyage.domain.TripStop;
import tn.esprit.planificateurdevoyage.service.IPackingItemService;
import tn.esprit.planificateurdevoyage.service.ITripActivityService;
import tn.esprit.planificateurdevoyage.service.ITripService;
import tn.esprit.planificateurdevoyage.service.ITripStopService;

/**
 * Vérifications de propriété utilisées par {@code @PreAuthorize} sur les ressources utilisateur.
 * Aligne le userId sur l'attribut Keycloak {@code userId} (ahmed=1, amine=2), sinon {@code compteId}.
 */
@Component("tripSecurity")
@RequiredArgsConstructor
public class TripSecurity {

    private final ITripService tripService;
    private final ITripStopService tripStopService;
    private final ITripActivityService tripActivityService;
    private final IPackingItemService packingItemService;

    public String currentUserId(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            Object userId = jwt.getClaims().get("userId");
            if (userId != null) {
                return String.valueOf(userId);
            }
            Object compteId = jwt.getClaims().get("compteId");
            if (compteId != null) {
                return String.valueOf(compteId);
            }
        }
        return null;
    }

    public boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }

    public boolean isCurrentUser(String userId, Authentication authentication) {
        String current = currentUserId(authentication);
        return current != null && userId != null && current.equals(userId);
    }

    public boolean isTripOwner(String tripId, Authentication authentication) {
        if (tripId == null) {
            return false;
        }
        Trip trip = tripService.findById(tripId);
        return isCurrentUser(trip.getUserId(), authentication);
    }

    public boolean isStopOwner(String stopId, Authentication authentication) {
        if (stopId == null) {
            return false;
        }
        TripStop stop = tripStopService.findById(stopId);
        return stop.getTrip() != null && isCurrentUser(stop.getTrip().getUserId(), authentication);
    }

    public boolean isTripActivityOwner(String tripActivityId, Authentication authentication) {
        if (tripActivityId == null) {
            return false;
        }
        TripActivity ta = tripActivityService.findById(tripActivityId);
        return ta.getStop() != null && ta.getStop().getTrip() != null
                && isCurrentUser(ta.getStop().getTrip().getUserId(), authentication);
    }

    public boolean isPackingItemOwner(String packingItemId, Authentication authentication) {
        if (packingItemId == null) {
            return false;
        }
        PackingItem item = packingItemService.findById(packingItemId);
        return item.getTrip() != null && isCurrentUser(item.getTrip().getUserId(), authentication);
    }

    public boolean canCreateTrip(Trip trip, Authentication authentication) {
        if (trip == null) {
            return false;
        }
        if (trip.getUserId() == null || trip.getUserId().isBlank()) {
            return currentUserId(authentication) != null;
        }
        return isCurrentUser(trip.getUserId(), authentication);
    }

    public boolean canCreateStop(TripStop stop, Authentication authentication) {
        return stop != null && stop.getTrip() != null && isTripOwner(stop.getTrip().getId(), authentication);
    }

    public boolean canCreateTripActivity(TripActivity ta, Authentication authentication) {
        return ta != null && ta.getStop() != null && isStopOwner(ta.getStop().getId(), authentication);
    }

    public boolean canCreatePackingItem(PackingItem item, Authentication authentication) {
        return item != null && item.getTrip() != null && isTripOwner(item.getTrip().getId(), authentication);
    }
}
