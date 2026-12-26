package tn.esprit.air_et_sante.service;

import java.util.List;
import tn.esprit.air_et_sante.domain.enums.NomTache;
import tn.esprit.air_et_sante.web.dto.TachePlanifieeDTO;

public interface ITachePlanifieeService {
    List<TachePlanifieeDTO> findAll();

    TachePlanifieeDTO findByNom(NomTache nom);

    TachePlanifieeDTO update(NomTache nom, TachePlanifieeDTO dto);

    /** Lance la tâche tout de suite ; la prochaine exécution prévue ne change pas. */
    TachePlanifieeDTO executer(NomTache nom);

    /** Lance les tâches dont l'heure est passée. */
    void executerTachesDues();
}
