package tn.esprit.air_et_sante.web.dto;

import java.time.LocalDateTime;
import java.util.List;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

/** Qualité de l'air à un endroit quelconque du monde ; rien n'est enregistré. nom est absent en mer. */
public record PointDTO(String nom, double latitude, double longitude, IndiceQualiteAir indice, String polluant,
                       LocalDateTime dateMesure, List<MesureDTO> mesures, ConseilDuJourDTO conseil) {
}
