package tn.esprit.air_et_sante.service.observer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.domain.AirReading;

/**
 * Observateur concret : notification par email (simulee via logs).
 */
@Slf4j
@Component
public class EmailNotificationObserver implements IAirReadingObserver {

    @Override
    public void onSeuilDepasse(AirReading airReading) {
        log.info("[EMAIL] Seuil depasse dans la zone {} : {} = {} {} (seuil {})",
                airReading.getAirZone().getNom(), airReading.getPollutant().getSymbole(),
                airReading.getConcentration(), airReading.getPollutant().getUnite(),
                airReading.getPollutant().getSeuilAlerte());
    }

    @Override
    public void onRetourNormale(AirReading airReading) {
        log.info("[EMAIL] Retour a la normale dans la zone {} pour {}",
                airReading.getAirZone().getNom(), airReading.getPollutant().getSymbole());
    }
}
