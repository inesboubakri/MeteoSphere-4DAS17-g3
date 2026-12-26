package tn.esprit.air_et_sante.service;

import java.util.List;
import tn.esprit.air_et_sante.web.dto.AbonnementDTO;
import tn.esprit.air_et_sante.web.dto.AlerteHistoriqueDTO;
import tn.esprit.air_et_sante.web.dto.NotificationDTO;

public interface IAlerteService {
    /** Compare chaque zone suivie à la situation précédente et crée les alertes nécessaires. */
    void verifier();

    /** Envoie l'email d'une alerte ; sans effet si elle est déjà partie. */
    void envoyer(Long alerteId);

    List<Long> enAttente();

    void renvoyer(Long alerteId);

    AbonnementDTO abonner(Long zoneId);

    void desabonner(Long zoneId);

    void desabonnerParJeton(String jeton);

    List<AbonnementDTO> mesAbonnements();

    List<NotificationDTO> mesNotifications();

    void marquerLues();

    List<AlerteHistoriqueDTO> historique();
}
