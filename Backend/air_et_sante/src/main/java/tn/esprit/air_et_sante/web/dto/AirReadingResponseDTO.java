package tn.esprit.air_et_sante.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AirReadingResponseDTO {

    private Long id;
    private Double concentration;
    private LocalDateTime dateMesure;
    private SourceReleve source;
    private IndiceQualiteAir indice;
    private Long zoneId;
    private String zoneNom;
    private Long pollutantId;
    private String pollutantSymbole;
    private String pollutantUnite;
    private Boolean seuilDepasse;
}
