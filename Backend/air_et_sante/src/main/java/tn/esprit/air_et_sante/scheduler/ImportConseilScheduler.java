package tn.esprit.air_et_sante.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.service.IConseilExterneService;

/** Va chercher les recommandations officielles pour chaque profil. */
@Component
@RequiredArgsConstructor
@Slf4j
public class ImportConseilScheduler {

    private final IConseilExterneService conseilExterneService;

    public int importer() {
        int total = conseilExterneService.importer();
        log.info("[SCHEDULER] {} conseil(s) officiel(s) ajoute(s)", total);
        return total;
    }
}
