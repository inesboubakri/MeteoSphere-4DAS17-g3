package tn.esprit.air_et_sante.web.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.SensitivityCache;
import tn.esprit.air_et_sante.web.dto.SensitivityCacheDTO;

@Mapper(componentModel = "spring")
public interface SensitivityCacheMapper {

    @Mapping(target = "id", source = "idCache")
    @Mapping(target = "pollutantIds", source = "pollutants")
    SensitivityCacheDTO toDto(SensitivityCache sensitivityCache);

    @Mapping(target = "idCache", source = "id")
    @Mapping(target = "dateMiseAJour", ignore = true)
    @Mapping(target = "pollutants", ignore = true)
    SensitivityCache toEntity(SensitivityCacheDTO dto);

    default Long toId(Pollutant pollutant) {
        return pollutant.getIdPollutant();
    }
}
