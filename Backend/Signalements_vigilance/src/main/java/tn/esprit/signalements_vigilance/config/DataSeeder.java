package tn.esprit.signalements_vigilance.config;

import tn.esprit.signalements_vigilance.dto.*;
import tn.esprit.signalements_vigilance.enums.*;
import tn.esprit.signalements_vigilance.service.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Donnees de test (script "seed" du cahier des charges) : actif si app.seed.enabled=true et base vide. */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ReportService reports;
    private final VoteService votes;
    private final CommentService comments;
    private final PhotoService photos;
    private final SubscriptionService subscriptions;
    private final BulletinService bulletins;
    private final StatsService stats;

    public DataSeeder(ReportService reports, VoteService votes, CommentService comments, PhotoService photos,
                      SubscriptionService subscriptions, BulletinService bulletins, StatsService stats) {
        this.reports = reports;
        this.votes = votes;
        this.comments = comments;
        this.photos = photos;
        this.subscriptions = subscriptions;
        this.bulletins = bulletins;
        this.stats = stats;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (stats.overview().total() > 0) {
            return; // deja rempli
        }
        // comptes de test Keycloak : ahmed = 1 (admin), amine = 2
        subscriptions.create(new SubscriptionDto.Request(2L, "TUN", null, NotificationChannel.APPLICATION, true));
        subscriptions.create(new SubscriptionDto.Request(2L, "BIZ", RiskType.VENT_FORT, NotificationChannel.APPLICATION, true));
        subscriptions.create(new SubscriptionDto.Request(12L, "SFX", RiskType.BROUILLARD, NotificationChannel.APPLICATION, true));

        // signalements (le 2e est un doublon du 1er : meme zone, meme type, a ~100 m)
        var pollution = reports.create(new ReportDto.Request(13L, RiskType.POLLUTION, 4,
                "Fumée épaisse près de la zone industrielle.", 33.8815, 10.0982, "GAB"));
        reports.create(new ReportDto.Request(14L, RiskType.POLLUTION, 3,
                "Forte odeur près du marché.", 33.8820, 10.0990, "GAB"));
        var vent = reports.create(new ReportDto.Request(2L, RiskType.VENT_FORT, 3,
                "Arbre couché près du port.", 37.2744, 9.8739, "BIZ"));
        var brouillard = reports.create(new ReportDto.Request(16L, RiskType.BROUILLARD, 2,
                "Visibilité réduite sur l'autoroute.", 34.7406, 10.7603, "SFX"));
        reports.create(new ReportDto.Request(15L, RiskType.INONDATION, 3,
                "Route coupée à l'entrée de la ville.", 36.5011, 8.7803, "JEN"));

        photos.add(pollution.id(), new PhotoDto.Request("https://example.com/photos/fumee-gabes.jpg", "Fumée au-dessus du port"));
        var commentaire = comments.add(pollution.id(), new CommentDto.Request(2L, null, "Je confirme, ça dure depuis ce matin."));
        comments.add(pollution.id(), new CommentDto.Request(13L, commentaire.id(), "Merci pour la confirmation."));
        votes.vote(pollution.id(), new VoteDto.Request(2L, VoteValue.CONFIRME));
        votes.vote(pollution.id(), new VoteDto.Request(18L, VoteValue.CONFIRME));
        votes.vote(vent.id(), new VoteDto.Request(17L, VoteValue.CONFIRME));
        votes.vote(brouillard.id(), new VoteDto.Request(19L, VoteValue.CONTESTE));

        // moderation : un signalement valide change la vigilance, donne un badge et previent les abonnes
        bulletins.create(new BulletinDto.Request(1L, "GAB", RiskType.POLLUTION, VigilanceLevel.JAUNE,
                "Pollution à Gabès : évitez les efforts en plein air.",
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(24)));
        reports.changeStatus(pollution.id(), new ReportDto.StatusRequest(ReportStatus.VALIDE));
        reports.changeStatus(vent.id(), new ReportDto.StatusRequest(ReportStatus.VALIDE));
        reports.changeStatus(brouillard.id(), new ReportDto.StatusRequest(ReportStatus.REJETE));

        log.info("Donnees de demonstration chargees (signalements, votes, abonnements, bulletin, vigilance).");
    }
}
