package tn.esprit.air_et_sante.service.strategy;

import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.config.AirQualityGlobalConfig;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

/**
 * Seuil fortement abaisse : asthmatique, enfant, personne agee.
 */
@Component
public class IndiceSensibleStrategy implements IIndiceStrategy {

    @Override
    public IndiceQualiteAir calculerIndice(Pollutant pollutant, AirReading airReading) {
        return IIndiceStrategy.classer(airReading.getConcentration(), pollutant.getSeuilAlerte(),
                AirQualityGlobalConfig.getInstance().getCoefficientSensible());
    }

    @Override
    public String getCode() {
        return "SENSIBLE";
    }
}
