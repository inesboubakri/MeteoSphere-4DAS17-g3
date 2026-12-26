package tn.esprit.air_et_sante.web.dto;

import java.time.LocalDateTime;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.TypeAlerte;

/** Ligne de la cloche. */
public record NotificationDTO(Long id, Long zoneId, String nomZone, TypeAlerte type, IndiceQualiteAir niveau,
                              String polluant, LocalDateTime date, boolean lue) {
}
