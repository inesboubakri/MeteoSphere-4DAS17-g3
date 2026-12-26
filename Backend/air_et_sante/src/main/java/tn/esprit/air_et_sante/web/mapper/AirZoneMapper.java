package tn.esprit.air_et_sante.web.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.web.dto.AirZoneDTO;

@Mapper(componentModel = "spring")
public interface AirZoneMapper {

    @Mapping(target = "id", source = "idZone")
    AirZoneDTO toDto(AirZone airZone);

    @Mapping(target = "idZone", source = "id")
    @Mapping(target = "origine", ignore = true)
    @Mapping(target = "proprietaireId", ignore = true)
    @Mapping(target = "pollutionSources", ignore = true)
    @Mapping(target = "airReadings", ignore = true)
    AirZone toEntity(AirZoneDTO dto);
}
