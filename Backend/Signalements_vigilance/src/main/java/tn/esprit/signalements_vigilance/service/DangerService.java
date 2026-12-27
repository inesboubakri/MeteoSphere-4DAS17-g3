package tn.esprit.signalements_vigilance.service;

import org.springframework.stereotype.Service;
import tn.esprit.signalements_vigilance.enums.RiskType;
import tn.esprit.signalements_vigilance.enums.VigilanceLevel;
import tn.esprit.signalements_vigilance.messaging.EvenementRecu;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Transforme les messages des autres microservices en vigilance : une valeur dangereuse cree un bulletin automatique,
 * avec une date de fin, donc le niveau de la zone redescend tout seul.
 */
@Service
public class DangerService {

    private static final double VENT_ORANGE = 60, VENT_ROUGE = 80;       // km/h
    private static final double PLUIE_ORANGE = 20, PLUIE_ROUGE = 50;     // mm
    private static final double CHALEUR_ORANGE = 40, CHALEUR_ROUGE = 45; // degres

    private final BulletinService bulletins;
    private final NotificationService notifications;

    public DangerService(BulletinService bulletins, NotificationService notifications) {
        this.bulletins = bulletins;
        this.notifications = notifications;
    }

    /** Seulement les prochaines 24 h : une tempete dans cinq jours ne doit pas mettre la zone en rouge aujourd'hui. */
    public void prevision(EvenementRecu.Prevision p) {
        String zone = Zones.code(p.zoneId() != null ? p.zoneId() : p.ville());
        LocalDateTime now = LocalDateTime.now();
        if (zone == null || p.dateCible() == null || p.dateCible().isAfter(now.plusHours(24))) {
            return;
        }
        LocalDateTime fin = "JOURNALIERE".equals(p.typePrevision())
                ? p.dateCible().toLocalDate().atTime(23, 59) : p.dateCible().plusHours(1);
        if (fin.isBefore(now)) {
            return;
        }
        annoncer(zone, RiskType.VENT_FORT, p.vitesseVent(), VENT_ORANGE, VENT_ROUGE, fin, "Vent de %.0f km/h prévu.");
        annoncer(zone, RiskType.INONDATION, p.precipitation(), PLUIE_ORANGE, PLUIE_ROUGE, fin, "Pluie de %.0f mm prévue.");
        annoncer(zone, RiskType.CANICULE, p.temperature(), CHALEUR_ORANGE, CHALEUR_ROUGE, fin, "Température de %.0f °C prévue.");
    }

    public void air(EvenementRecu.Air a) {
        String zone = Zones.code(a.zone());
        if (!Zones.connue(zone) || a.nouveauNiveau() == null || a.polluant() == null) {
            return; // lieu personnel d'un utilisateur
        }
        VigilanceLevel niveau = switch (a.nouveauNiveau()) {
            case "MAUVAIS" -> VigilanceLevel.JAUNE;
            case "TRES_MAUVAIS" -> VigilanceLevel.ORANGE;
            case "DANGEREUX" -> VigilanceLevel.ROUGE;
            default -> VigilanceLevel.VERT;
        };
        // ponytail: un seul bulletin par zone, donc si deux polluants sont mauvais, seul le plus grave est suivi
        String debut = a.polluant() + " : ";
        if (niveau == VigilanceLevel.VERT) {
            bulletins.terminer(zone, RiskType.POLLUTION, debut);
        } else {
            bulletins.annoncer(zone, RiskType.POLLUTION, niveau, LocalDateTime.now().plusHours(24),
                    debut + "qualité de l'air dégradée.");
        }
    }

    public void mesure(EvenementRecu.Mesure m) {
        String zone = Zones.code(m.zoneId());
        if (zone == null || m.type() == null || m.timestamp() == null
                || Duration.between(m.timestamp(), Instant.now()).abs().toHours() >= 3) {
            return;
        }
        LocalDateTime fin = LocalDateTime.now().plusHours(3);
        switch (m.type().toLowerCase()) {
            case "temperature" -> annoncer(zone, RiskType.CANICULE, m.value(), CHALEUR_ORANGE, CHALEUR_ROUGE, fin, "%.0f °C mesurés.");
            case "wind_speed" -> annoncer(zone, RiskType.VENT_FORT, m.value(), VENT_ORANGE, VENT_ROUGE, fin, "Vent de %.0f km/h mesuré.");
            case "precipitation" -> annoncer(zone, RiskType.INONDATION, m.value(), PLUIE_ORANGE, PLUIE_ROUGE, fin, "Pluie de %.0f mm mesurée.");
            default -> { } // humidité, polluants... : pas de risque associé
        }
    }

    public void demandeAide(EvenementRecu.DemandeAide d) {
        if (d.zoneId() != null && "CRITIQUE".equals(d.urgence())) {
            notifications.onHelpRequested(Zones.code(d.zoneId()), d.typeAide(), d.userId());
        }
    }

    private void annoncer(String zone, RiskType type, Double valeur, double orange, double rouge, LocalDateTime fin, String texte) {
        if (valeur != null && valeur >= orange) {
            bulletins.annoncer(zone, type, valeur >= rouge ? VigilanceLevel.ROUGE : VigilanceLevel.ORANGE, fin,
                    String.format(texte, valeur));
        }
    }
}
