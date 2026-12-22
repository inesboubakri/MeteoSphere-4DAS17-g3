package tn.esprit.air_et_sante.service.strategy;

import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

/**
 * Seuil d'alerte complet : adulte sain, et indice enregistre dans les releves.
 */
@Component
public class IndiceStandardStrategy implements IIndiceStrategy {

    @Override
    public IndiceQualiteAir calculerIndice(Pollutant pollutant, AirReading airReading) {
        return IIndiceStrategy.classer(airReading.getConcentration(), pollutant.getSeuilAlerte(),
                1);
    }

    @Override
    public String getCode() {
        return "STANDARD";
    }
}
