package tn.esprit.prevision.service;

import java.util.List;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.web.dto.ConsensusDTO;

public interface IConsensusService {
    /** Remplace la température des prévisions finales par la moyenne pondérée des modèles (sans enregistrer). */
    void appliquer(Long cityId, List<Forecast> finales);
    /** À appeler quand la précision d'un modèle change : les prévisions à venir de la ville sont recalculées. */
    void recalculer(Long cityId);
    ConsensusDTO consulter(Long idForecast);
}
