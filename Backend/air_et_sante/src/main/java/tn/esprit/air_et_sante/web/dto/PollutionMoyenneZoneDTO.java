package tn.esprit.air_et_sante.web.dto;

public record PollutionMoyenneZoneDTO(Long zoneId, String nomZone, Long pollutantId, String symbole,
                                      Double concentrationMoyenne) {
}
