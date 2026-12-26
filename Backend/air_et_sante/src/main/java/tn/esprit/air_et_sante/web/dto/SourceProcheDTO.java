package tn.esprit.air_et_sante.web.dto;

import java.util.List;
import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;

/** Source possible trouvée sur la carte. Les polluants sont déduits du type, ils ne sont pas mesurés. */
public record SourceProcheDTO(String osmId, String nom, TypeSourcePollution type, double latitude, double longitude,
                              double distanceKm, List<Long> pollutantIds, boolean masquee) {
}
