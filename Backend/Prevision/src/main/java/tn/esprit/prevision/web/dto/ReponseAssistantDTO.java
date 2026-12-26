package tn.esprit.prevision.web.dto;


/** parIa = false : réponse construite avec les prévisions enregistrées, sans intelligence artificielle. */
public record ReponseAssistantDTO(String texte, boolean parIa) {
}
