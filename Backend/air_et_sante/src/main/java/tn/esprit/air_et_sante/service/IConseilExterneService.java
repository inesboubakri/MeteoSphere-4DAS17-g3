package tn.esprit.air_et_sante.service;

import java.util.List;
import tn.esprit.air_et_sante.web.dto.ConseilExterneDTO;

public interface IConseilExterneService {
    /** Lit les API et enregistre les nouveaux conseils ; renvoie leur nombre. */
    int importer();

    List<ConseilExterneDTO> findAll();

    ConseilExterneDTO findById(Long id);

    ConseilExterneDTO update(Long id, ConseilExterneDTO dto);

    /** Le conseil est gardé en base mais n'est plus montré : sinon le prochain import le ramènerait. */
    void masquer(Long id);

    /** Conseils pour le profil et les situations de l'utilisateur connecté. */
    List<ConseilExterneDTO> pourMoi();
}
