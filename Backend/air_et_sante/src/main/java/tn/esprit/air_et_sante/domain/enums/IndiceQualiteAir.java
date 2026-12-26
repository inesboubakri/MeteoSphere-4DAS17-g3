package tn.esprit.air_et_sante.domain.enums;

public enum IndiceQualiteAir {
    BON, MOYEN, MAUVAIS, TRES_MAUVAIS, DANGEREUX;

    /** Texte lisible pour les emails et l'assistant. */
    public String libelle() {
        return this == TRES_MAUVAIS ? "très mauvais" : name().toLowerCase(java.util.Locale.ROOT);
    }
}
