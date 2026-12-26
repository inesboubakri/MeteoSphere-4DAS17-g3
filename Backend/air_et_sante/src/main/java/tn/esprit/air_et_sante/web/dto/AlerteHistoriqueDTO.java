package tn.esprit.air_et_sante.web.dto;

import java.time.LocalDateTime;
import tn.esprit.air_et_sante.domain.enums.StatutAlerte;
import tn.esprit.air_et_sante.domain.enums.TypeAlerte;

/** Vue de l'administrateur : l'adresse est en partie cachée et le profil santé n'apparaît pas. */
public record AlerteHistoriqueDTO(Long id, String email, String nomZone, TypeAlerte type, StatutAlerte statut,
                                  int tentatives, String erreur, LocalDateTime dateCreation) {
}
