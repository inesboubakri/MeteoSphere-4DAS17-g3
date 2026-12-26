package tn.esprit.air_et_sante.web.dto;

// Copie du JSON de l'API du CDC : content contient la page en HTML
public record CdcResponse(Fiche results) {

    public record Fiche(String content, String sourceUrl) {
    }
}
