package tn.esprit.air_et_sante.web.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.web.dto.PollutantDTO;

@Mapper(componentModel = "spring")
public interface PollutantMapper {

    @Mapping(target = "id", source = "idPollutant")
    PollutantDTO toDto(Pollutant pollutant);

    @Mapping(target = "idPollutant", source = "id")
    @Mapping(target = "airReadings", ignore = true)
    @Mapping(target = "healthAdvices", ignore = true)
    @Mapping(target = "pollutionSources", ignore = true)
    @Mapping(target = "sensitivityCaches", ignore = true)
    Pollutant toEntity(PollutantDTO dto);
}
