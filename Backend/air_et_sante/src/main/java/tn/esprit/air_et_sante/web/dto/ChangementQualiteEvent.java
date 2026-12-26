package tn.esprit.air_et_sante.web.dto;

import java.time.LocalDateTime;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

/** Contenu JSON de l'événement air.quality.changed, pour les autres microservices. */
public record ChangementQualiteEvent(Long zoneId, String zone, String polluant, Double concentration, String unite,
                                     IndiceQualiteAir ancienNiveau, IndiceQualiteAir nouveauNiveau,
                                     LocalDateTime dateMesure) {
}
