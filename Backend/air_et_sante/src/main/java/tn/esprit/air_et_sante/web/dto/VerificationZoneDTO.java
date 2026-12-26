package tn.esprit.air_et_sante.web.dto;

import java.util.Map;

/**
 * Résultat du contrôle d'une zone. erreurs : un message par champ, vide si tout va bien.
 * lieu : vrai lieu reconnu à cette position ; absent si les services de cartes ne répondent pas.
 */
public record VerificationZoneDTO(Map<String, String> erreurs, String lieu) {
}
