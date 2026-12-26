package tn.esprit.prevision.service;

public interface IForecastImportService {
    /** Importe une ville ; renvoie le nombre de prévisions enregistrées. */
    int importerVille(Long cityId);
    /** Importe toutes les villes ; une ville en erreur n'empêche pas les autres. */
    int importerTout();
}
