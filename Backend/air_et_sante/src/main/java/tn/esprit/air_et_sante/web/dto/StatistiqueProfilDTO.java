package tn.esprit.air_et_sante.web.dto;

import tn.esprit.air_et_sante.domain.enums.ProfilSante;

// Statistique anonyme : aucun identifiant d'utilisateur
public record StatistiqueProfilDTO(ProfilSante profil, Long nombrePersonnes) {
}
