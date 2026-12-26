package tn.esprit.air_et_sante.web.dto;

// Copie du JSON de MyMemory ; responseStatus peut être un nombre ou un texte
public record TraductionResponse(Donnees responseData, String responseStatus, Boolean quotaFinished) {

    public record Donnees(String translatedText) {
    }
}
