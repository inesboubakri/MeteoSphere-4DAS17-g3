package tn.esprit.air_et_sante.domain.enums;

import java.time.LocalTime;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Tâches automatiques, avec leur fréquence de départ. minimumMinutes protège les API gratuites. */
@Getter
@RequiredArgsConstructor
public enum NomTache {
    IMPORT_OPEN_METEO("Mise à jour des zones", "Lit Open-Meteo pour toutes les zones et ajoute les nouvelles mesures.",
            10, 1, UniteFrequence.HEURES, null),
    IMPORT_CONSEILS("Recommandations officielles", "Lit les conseils du CDC et de MyHealthfinder, puis les traduit en français.",
            1440, 7, UniteFrequence.JOURS, LocalTime.of(3, 0)),
    DEPASSEMENTS_SEUIL("Dépassements de seuil", "Cherche les relevés des dernières 24 heures au-dessus du seuil et écrit les alertes dans les logs.",
            1, 1, UniteFrequence.JOURS, LocalTime.of(7, 0)),
    INDICES_MANQUANTS("Indices manquants", "Calcule l'indice des relevés qui n'en ont pas.",
            1, 1, UniteFrequence.JOURS, LocalTime.of(1, 0)),
    RELANCE_EMAILS("Emails en attente", "Renvoie les emails d'alerte qui n'ont pas pu partir.",
            1, 5, UniteFrequence.MINUTES, null),
    SUPPRESSION_ANCIENS("Anciens relevés", "Supprime les relevés d'Open-Meteo de plus de 30 jours, jamais ceux saisis à la main.",
            60, 1, UniteFrequence.JOURS, LocalTime.of(2, 30));

    private final String titre;
    private final String description;
    private final int minimumMinutes;
    private final int intervalleDepart;
    private final UniteFrequence uniteDepart;
    private final LocalTime heureDepart;
}
