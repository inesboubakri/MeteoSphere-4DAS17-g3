package tn.esprit.air_et_sante.web.dto;

import java.time.LocalDateTime;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

/** Qualité actuelle d'une zone : celle de son pire polluant. ancienne = mesure trop vieille pour être fiable. */
public record ZoneQualiteDTO(Long zoneId, String nomZone, IndiceQualiteAir indice, String polluant,
                             Double concentration, String unite, LocalDateTime dateMesure, boolean ancienne) {
}
