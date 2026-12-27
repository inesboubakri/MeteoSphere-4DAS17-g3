package tn.esprit.signalements_vigilance.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import tn.esprit.signalements_vigilance.repository.*;

import java.util.Optional;

/**
 * Qui est connecte, et a qui appartient une ligne. L'utilisateur vient toujours du token, jamais du corps de la requete.
 * Une ligne absente est acceptee ici : le service repond ensuite 404.
 */
@Component("acces")
public class Acces {

    private final ReportRepository reports;
    private final ReportPhotoRepository photos;
    private final CommentRepository comments;
    private final VoteRepository votes;
    private final NotificationSubscriptionRepository subscriptions;

    public Acces(ReportRepository reports, ReportPhotoRepository photos, CommentRepository comments,
                 VoteRepository votes, NotificationSubscriptionRepository subscriptions) {
        this.reports = reports;
        this.photos = photos;
        this.comments = comments;
        this.votes = votes;
        this.subscriptions = subscriptions;
    }

    /** userId du token (ahmed 1, amine 2), sinon compteId pour un compte cree sur la page d'inscription. */
    public static Long userId(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jeton) {
            for (String champ : new String[]{"userId", "compteId"}) {
                Object valeur = jeton.getToken().getClaims().get(champ);
                if (valeur != null) {
                    return Long.valueOf(valeur.toString());
                }
            }
        }
        throw new AccessDeniedException("Token sans numero d'utilisateur");
    }

    public static boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }

    public boolean signalement(Long id, Authentication a) {
        return estAMoi(reports.findById(id).map(r -> r.getUserId()), a);
    }

    public boolean photo(Long id, Authentication a) {
        return photos.findById(id).map(p -> signalement(p.getReport().getId(), a)).orElse(true);
    }

    public boolean commentaire(Long id, Authentication a) {
        return estAMoi(comments.findById(id).map(c -> c.getUserId()), a);
    }

    public boolean vote(Long id, Authentication a) {
        return estAMoi(votes.findById(id).map(v -> v.getUserId()), a);
    }

    public boolean abonnement(Long id, Authentication a) {
        return estAMoi(subscriptions.findById(id).map(s -> s.getUserId()), a);
    }

    private static boolean estAMoi(Optional<Long> proprietaire, Authentication a) {
        return proprietaire.isEmpty() || proprietaire.get().equals(userId(a));
    }
}
