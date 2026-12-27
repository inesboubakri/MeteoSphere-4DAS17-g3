package tn.esprit.ingestion.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.ingestion.domain.*;
import tn.esprit.ingestion.repository.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Données de départ, si la base est vide. La vraie météo arrive avec la première collecte, 20 secondes plus tard. */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

    private static final List<MonitoredZone> ZONES = List.of(
            new MonitoredZone("ARI", "Ariana", 36.87, 10.16, true),
            new MonitoredZone("BEJ", "Béja", 36.73, 9.18, true),
            new MonitoredZone("BEN", "Ben Arous", 36.75, 10.22, true),
            new MonitoredZone("BIZ", "Bizerte", 37.27, 9.87, true),
            new MonitoredZone("DJE", "Djerba", 33.81, 10.85, true),
            new MonitoredZone("GAB", "Gabès", 33.88, 10.1, true),
            new MonitoredZone("GAF", "Gafsa", 34.43, 8.78, true),
            new MonitoredZone("JEN", "Jendouba", 36.5, 8.78, true),
            new MonitoredZone("KAI", "Kairouan", 35.68, 10.1, true),
            new MonitoredZone("KAS", "Kasserine", 35.17, 8.84, true),
            new MonitoredZone("KEB", "Kébili", 33.7, 8.97, true),
            new MonitoredZone("MAN", "La Manouba", 36.81, 10.1, true),
            new MonitoredZone("KEF", "Le Kef", 36.17, 8.7, true),
            new MonitoredZone("MAH", "Mahdia", 35.5, 11.06, true),
            new MonitoredZone("MED", "Médenine", 33.35, 10.51, true),
            new MonitoredZone("MON", "Monastir", 35.76, 10.81, true),
            new MonitoredZone("NAB", "Nabeul", 36.46, 10.74, true),
            new MonitoredZone("SFX", "Sfax", 34.74, 10.76, true),
            new MonitoredZone("SID", "Sidi Bouzid", 35.04, 9.49, true),
            new MonitoredZone("SIL", "Siliana", 36.09, 9.37, true),
            new MonitoredZone("SOU", "Sousse", 35.83, 10.64, true),
            new MonitoredZone("TAT", "Tataouine", 32.93, 10.45, true),
            new MonitoredZone("TOZ", "Tozeur", 33.92, 8.13, true),
            new MonitoredZone("TUN", "Tunis", 36.81, 10.18, true),
            new MonitoredZone("ZAG", "Zaghouan", 36.4, 10.14, true));

    private final MonitoredZoneRepository zones;
    private final ProviderRepository providers;
    private final IngestionJobRepository jobs;
    private final IngestionErrorRepository errors;

    @Override
    public void run(ApplicationArguments args) {
        if (zones.count() > 0) {
            return; // déjà rempli
        }
        zones.saveAll(ZONES);
        providers.save(new Provider("open-meteo", "Open-Meteo", "https://api.open-meteo.com", "OPEN_METEO", 1800, true));
        providers.save(new Provider("openweather", "OpenWeather", "https://api.openweathermap.org/data/2.5", "OPEN_WEATHER", 3600, false));
        // une collecte ratée, pour avoir une erreur à traiter dans l'écran de l'admin
        Instant hier = Instant.now().minus(1, ChronoUnit.DAYS);
        IngestionJob ratee = jobs.save(IngestionJob.builder().idProvider("openweather").dateDebut(hier).dateFin(hier.plusSeconds(1))
                .statut(StatutJob.ECHEC).nbObservations(0).build());
        errors.save(IngestionError.builder().idJob(ratee.getIdJob()).message("La clé API OpenWeather n'est pas configurée.")
                .codeHttp(0).dateErreur(hier).traite(false).build());
        log.info("Données de départ ajoutées : {} zones et 2 sources", ZONES.size());
    }
}
