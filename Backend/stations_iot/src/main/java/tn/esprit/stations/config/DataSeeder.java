package tn.esprit.stations.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.stations.domain.*;
import tn.esprit.stations.repository.*;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static tn.esprit.stations.domain.StatutStation.*;
import static tn.esprit.stations.domain.TypeCapteur.*;

/**
 * Données fictives, si la base est vide. L'historique reste dans cette base : il n'est pas publié,
 * pour ne pas fausser Prévisions. Trois pannes sont prévues pour la démonstration.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

    private final StationRepository stations;
    private final SensorRepository sensors;
    private final MeasurementRepository measurements;
    private final MaintenanceInterventionRepository interventions;

    @Override
    public void run(ApplicationArguments args) {
        if (!Long.valueOf(0).equals(stations.count().block())) {
            return; // déjà rempli
        }
        stations.saveAll(List.of(
                new Station("s1", "Station Tunis-Carthage", 36.85, 10.22, "TUN", EN_LIGNE),
                new Station("s2", "Station Sfax Port", 34.73, 10.77, "SFX", EN_LIGNE),
                new Station("s3", "Station Bizerte Nord", 37.29, 9.86, "BIZ", EN_LIGNE),
                new Station("s4", "Station Aïn Draham", 36.78, 8.69, "JEN", EN_LIGNE),
                new Station("s5", "Station Tozeur Oasis", 33.92, 8.13, "TOZ", HORS_LIGNE),
                new Station("s6", "Station Gabès Zone industrielle", 33.91, 10.09, "GAB", EN_LIGNE),
                new Station("s7", "Station Sousse Corniche", 35.84, 10.63, "SOU", EN_MAINTENANCE))).blockLast();

        // 6 minutes : le simulateur (toutes les 5 minutes) prend aussitôt le relais
        Instant maintenant = Instant.now().minus(Duration.ofMinutes(6));
        List<Sensor> capteurs = new ArrayList<>();
        List<Measurement> mesures = new ArrayList<>();
        ajouter(capteurs, mesures, "c1", "s1", TEMPERATURE, 14.5, 3, maintenant, true);
        ajouter(capteurs, mesures, "c2", "s1", HUMIDITE, 72, 10, maintenant, true);
        ajouter(capteurs, mesures, "c4", "s1", PRESSION, 1017, 2, maintenant, true);
        ajouter(capteurs, mesures, "c9", "s2", TEMPERATURE, 15, 3, maintenant, true);
        ajouter(capteurs, mesures, "c5", "s3", VENT, 24, 8, maintenant, true);
        ajouter(capteurs, mesures, "c6", "s3", TEMPERATURE, 13.5, 2.5, maintenant, true);
        ajouter(capteurs, mesures, "c7", "s4", PLUIE, 0.4, 0.4, maintenant, true);
        ajouter(capteurs, mesures, "c10", "s6", TEMPERATURE, 15.5, 3, maintenant, true);
        ajouter(capteurs, mesures, "c12", "s7", HUMIDITE, 70, 8, maintenant.minus(Duration.ofDays(1)), false).setStatut(EN_MAINTENANCE);
        // les trois pannes : anémomètre bloqué, station muette depuis deux jours, capteur jamais branché
        ajouter(capteurs, mesures, "c3", "s2", VENT, 32, 0, maintenant.minus(Duration.ofHours(1)), false).setPanne("Valeur bloquée à 32.0 km/h");
        ajouter(capteurs, mesures, "c8", "s5", TEMPERATURE, 16, 4, maintenant.minus(Duration.ofDays(2)), false).setPanne("Silencieux depuis deux jours");
        capteurs.add(Sensor.builder().idSensor("c11").idStation("s6").type(PARTICULES_FINES).unite(PARTICULES_FINES.unite)
                .panne("Aucune mesure reçue").build());
        capteurs.stream().filter(c -> c.getPanne() != null).forEach(c -> c.setStatut(HORS_LIGNE));
        sensors.saveAll(capteurs).blockLast();
        measurements.saveAll(mesures).blockLast();

        LocalDate jour = LocalDate.now();
        interventions.saveAll(List.of(
                new MaintenanceIntervention("i1", "s2", TypeIntervention.REMPLACEMENT, jour.plusDays(2), "Anémomètre bloqué à changer", "K. Trabelsi"),
                new MaintenanceIntervention("i2", "s7", TypeIntervention.CALIBRATION, jour, "Réglage du capteur d'humidité", "M. Gharbi"),
                new MaintenanceIntervention("i3", "s1", TypeIntervention.NETTOYAGE, jour.minusDays(6), "Nettoyage après une tempête de sable", "K. Trabelsi"))).blockLast();
        log.info("Données de départ ajoutées : 7 stations, {} capteurs, {} mesures et 3 interventions", capteurs.size(), mesures.size());
    }

    /** Une mesure par heure pendant 24 heures, plus chaude ou plus forte l'après-midi. */
    private static Sensor ajouter(List<Sensor> capteurs, List<Measurement> mesures, String id, String idStation, TypeCapteur type,
                                  double moyenne, double variation, Instant derniere, boolean simule) {
        for (int h = 0; h < 24; h++) {
            Instant date = derniere.minus(Duration.ofHours(h));
            double heure = date.atZone(ZoneId.systemDefault()).getHour();
            double valeur = moyenne + variation * Math.cos((heure - 15) / 24 * 2 * Math.PI);
            mesures.add(Measurement.builder().idSensor(id).idStation(idStation).unite(type.unite)
                    .valeur(Math.round(valeur * 10) / 10.0).timestamp(date).build());
        }
        Sensor capteur = Sensor.builder().idSensor(id).idStation(idStation).type(type).unite(type.unite).statut(EN_LIGNE)
                .simule(simule).derniereMesure(derniere).build();
        capteurs.add(capteur);
        return capteur;
    }
}
