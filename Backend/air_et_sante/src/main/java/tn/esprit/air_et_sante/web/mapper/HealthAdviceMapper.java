package tn.esprit.air_et_sante.web.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.air_et_sante.domain.HealthAdvice;
import tn.esprit.air_et_sante.web.dto.HealthAdviceDTO;

@Mapper(componentModel = "spring")
public interface HealthAdviceMapper {

    @Mapping(target = "id", source = "idAdvice")
    @Mapping(target = "pollutantId", source = "pollutant.idPollutant")
    HealthAdviceDTO toDto(HealthAdvice healthAdvice);

    @Mapping(target = "idAdvice", source = "id")
    @Mapping(target = "pollutant", ignore = true)
    HealthAdvice toEntity(HealthAdviceDTO dto);
}
