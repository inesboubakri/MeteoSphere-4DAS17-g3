package tn.esprit.air_et_sante.web.dto;


/** parIa = false : l'IA n'a pas répondu, le texte vient des mesures et des conseils enregistrés. */
public record ReponseAssistantDTO(String texte, boolean parIa) {
}
