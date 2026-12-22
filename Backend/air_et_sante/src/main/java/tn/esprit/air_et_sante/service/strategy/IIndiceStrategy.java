package tn.esprit.air_et_sante.service.strategy;

import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

public interface IIndiceStrategy {
    IndiceQualiteAir calculerIndice(Pollutant pollutant, AirReading airReading);
    String getCode(); // utilise pour selectionner dynamiquement la strategie

    /**
     * Classe une concentration selon son rapport au seuil :
     * BON jusqu'a 50 %, MOYEN jusqu'a 100 %, MAUVAIS jusqu'a 150 %,
     * TRES_MAUVAIS jusqu'a 200 %, DANGEREUX au-dela.
     */
    static IndiceQualiteAir classer(Double concentration, Double seuilAlerte, double coefficient) {
        if (concentration == null || seuilAlerte == null || seuilAlerte <= 0) {
            return null; // sans seuil, l'indice ne peut pas etre calcule
        }
        double ratio = concentration / (seuilAlerte * coefficient);
        if (ratio <= 0.5) {
            return IndiceQualiteAir.BON;
        }
        if (ratio <= 1) {
            return IndiceQualiteAir.MOYEN;
        }
        if (ratio <= 1.5) {
            return IndiceQualiteAir.MAUVAIS;
        }
        if (ratio <= 2) {
            return IndiceQualiteAir.TRES_MAUVAIS;
        }
        return IndiceQualiteAir.DANGEREUX;
    }
}
