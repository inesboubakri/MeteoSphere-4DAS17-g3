package tn.esprit.air_et_sante.service.strategy;

import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.config.AirQualityGlobalConfig;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

/**
 * Seuil abaisse : l'effort augmente la quantite d'air respiree.
 */
@Component
public class IndiceSportifStrategy implements IIndiceStrategy {

    @Override
    public IndiceQualiteAir calculerIndice(Pollutant pollutant, AirReading airReading) {
        return IIndiceStrategy.classer(airReading.getConcentration(), pollutant.getSeuilAlerte(),
                AirQualityGlobalConfig.getInstance().getCoefficientSportif());
    }

    @Override
    public String getCode() {
        return "SPORTIF";
    }
}
