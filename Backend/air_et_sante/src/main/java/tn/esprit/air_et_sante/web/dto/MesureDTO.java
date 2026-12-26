package tn.esprit.air_et_sante.web.dto;

import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

public record MesureDTO(String polluant, Double concentration, String unite, IndiceQualiteAir indice) {
}
