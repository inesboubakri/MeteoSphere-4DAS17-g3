package tn.esprit.air_et_sante.web.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import tn.esprit.air_et_sante.domain.TachePlanifiee;
import tn.esprit.air_et_sante.web.dto.TachePlanifieeDTO;

@Mapper(componentModel = "spring")
public interface TachePlanifieeMapper {

    @Mapping(target = "titre", source = "nom.titre")
    @Mapping(target = "description", source = "nom.description")
    @Mapping(target = "minimumMinutes", source = "nom.minimumMinutes")
    TachePlanifieeDTO toDto(TachePlanifiee tache);
}
