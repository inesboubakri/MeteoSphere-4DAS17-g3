package tn.esprit.air_et_sante.scheduler;

import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.config.AirQualityGlobalConfig;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;
import tn.esprit.air_et_sante.repository.IAirReadingRepository;
import tn.esprit.air_et_sante.service.IAirReadingService;

/** Garde les mesures à jour sans intervention de l'administrateur. */
@Component
@RequiredArgsConstructor
@Slf4j
public class ImportOpenMeteoScheduler {

    private final IAirReadingService airReadingService;
    private final IAirReadingRepository airReadingRepository;

    public int importer() {
        int total = airReadingService.importerToutesLesZones();
        log.info("[SCHEDULER] Open-Meteo : {} releve(s) ajoute(s)", total);
        return total;
    }

    /** Les relevés saisis à la main (CAPTEUR) ne sont jamais supprimés. */
    @Transactional
    public int supprimerAnciens() {
        int jours = AirQualityGlobalConfig.getInstance().getConservationJours();
        int total = airReadingRepository.supprimerAvant(SourceReleve.API,
                LocalDateTime.now(ZoneId.systemDefault()).minusDays(jours));
        log.info("[SCHEDULER] {} releve(s) API de plus de {} jours supprime(s)", total, jours);
        return total;
    }
}
