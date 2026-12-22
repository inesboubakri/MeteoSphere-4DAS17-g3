package tn.esprit.air_et_sante.web.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.PollutionSource;
import tn.esprit.air_et_sante.web.dto.PollutionSourceDTO;

@Mapper(componentModel = "spring")
public interface PollutionSourceMapper {

    @Mapping(target = "id", source = "idSource")
    @Mapping(target = "zoneId", source = "airZone.idZone")
    @Mapping(target = "pollutantIds", source = "pollutants")
    PollutionSourceDTO toDto(PollutionSource pollutionSource);

    @Mapping(target = "idSource", source = "id")
    @Mapping(target = "airZone", ignore = true)
    @Mapping(target = "pollutants", ignore = true)
    PollutionSource toEntity(PollutionSourceDTO dto);

    default Long toId(Pollutant pollutant) {
        return pollutant.getIdPollutant();
    }
}
