package tn.esprit.air_et_sante.web.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.web.dto.AirReadingRequestDTO;
import tn.esprit.air_et_sante.web.dto.AirReadingResponseDTO;

@Mapper(componentModel = "spring")
public interface AirReadingMapper {

    @Mapping(target = "id", source = "idReading")
    @Mapping(target = "zoneId", source = "airZone.idZone")
    @Mapping(target = "zoneNom", source = "airZone.nom")
    @Mapping(target = "pollutantId", source = "pollutant.idPollutant")
    @Mapping(target = "pollutantSymbole", source = "pollutant.symbole")
    @Mapping(target = "pollutantUnite", source = "pollutant.unite")
    @Mapping(target = "seuilDepasse", ignore = true)
    AirReadingResponseDTO toDto(AirReading airReading);

    @Mapping(target = "idReading", ignore = true)
    @Mapping(target = "indice", ignore = true)
    @Mapping(target = "airZone", ignore = true)
    @Mapping(target = "pollutant", ignore = true)
    AirReading toEntity(AirReadingRequestDTO dto);
}
