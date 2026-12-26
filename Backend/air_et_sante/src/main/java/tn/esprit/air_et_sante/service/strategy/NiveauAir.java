package tn.esprit.air_et_sante.service.strategy;

import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

/** Niveau de l'air pour un profil et relevé du polluant responsable. */
public record NiveauAir(IndiceQualiteAir niveau, AirReading pire) {
}
