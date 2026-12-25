package tn.esprit.air_et_sante.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.config.AirQualityGlobalConfig;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.repository.IAirReadingRepository;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DepassementSeuilScheduler {
    private final IAirReadingRepository airReadingRepository;

    /** Renvoie le nombre de dépassements, affiché dans la page d'administration. */
    @Scheduled(cron = "0 0 7 * * *")
    public int alerterDepassements() {
        int fenetreHeures =
                AirQualityGlobalConfig.getInstance()
                        .getFenetreAlerteHeures();
        List<AirReading> depassements =
                airReadingRepository.trouverDepassementsDepuis(
                        LocalDateTime.now(ZoneId.systemDefault()).minusHours(fenetreHeures)
                );
        depassements.forEach(r -> log.warn(
                "[ALERTE POLLUTION] Zone {} - {} = {} {} - seuil {}",
                r.getAirZone().getNom(), r.getPollutant().getSymbole(), r.getConcentration(),
                r.getPollutant().getUnite(), r.getPollutant().getSeuilAlerte()
        ));
        log.info("[SCHEDULER] {} depassement(s) detecte(s) sur {}h", depassements.size(), fenetreHeures);
        return depassements.size();
    }
}
