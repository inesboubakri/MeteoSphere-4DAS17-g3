package tn.esprit.air_et_sante.web.dto;

import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

/** Résumé d'un polluant dans une zone sur une période ; indice est celui de la moyenne. */
public record SyntheseZoneDTO(Long zoneId, String nomZone, Long pollutantId, String symbole, String unite,
                              Double seuilAlerte, Double moyenne, Double maximum, Long nombreReleves,
                              IndiceQualiteAir indice) {

    /** Utilisé par la requête JPQL : l'indice est calculé ensuite avec la stratégie. */
    public SyntheseZoneDTO(Long zoneId, String nomZone, Long pollutantId, String symbole, String unite,
                           Double seuilAlerte, Double moyenne, Double maximum, Long nombreReleves) {
        this(zoneId, nomZone, pollutantId, symbole, unite, seuilAlerte, moyenne, maximum, nombreReleves, null);
    }

    public SyntheseZoneDTO avecIndice(IndiceQualiteAir valeur) {
        return new SyntheseZoneDTO(zoneId, nomZone, pollutantId, symbole, unite, seuilAlerte, moyenne, maximum,
                nombreReleves, valeur);
    }
}
