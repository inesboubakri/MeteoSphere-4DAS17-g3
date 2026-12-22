package tn.esprit.air_et_sante.web.dto;

import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;

import java.time.LocalDateTime;
import java.util.List;

// Niveau et conseils pour un polluant, selon le profil santé de l'utilisateur
public record ConseilPersonnaliseDTO(Long pollutantId, String pollutantSymbole, Double concentration,
                                     LocalDateTime dateMesure, IndiceQualiteAir niveau,
                                     boolean polluantSurveille, List<String> messages) {
}
