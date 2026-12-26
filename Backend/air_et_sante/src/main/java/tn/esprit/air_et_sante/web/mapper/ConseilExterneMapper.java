package tn.esprit.air_et_sante.web.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.air_et_sante.domain.ConseilExterne;
import tn.esprit.air_et_sante.web.dto.ConseilExterneDTO;

@Mapper(componentModel = "spring")
public interface ConseilExterneMapper {

    @Mapping(target = "id", source = "idConseil")
    ConseilExterneDTO toDto(ConseilExterne conseil);
}
