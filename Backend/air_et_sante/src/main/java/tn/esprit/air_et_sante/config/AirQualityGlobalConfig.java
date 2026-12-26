package tn.esprit.air_et_sante.config;

public final class AirQualityGlobalConfig {
    private static volatile AirQualityGlobalConfig instance;
    private final int fenetreAlerteHeures;
    private final int fraicheurHeures;
    private final int conservationJours;
    private final double coefficientSportif;
    private final double coefficientSensible;

    private AirQualityGlobalConfig() {
        this.fenetreAlerteHeures = 24;
        // Au-delà, une mesure est affichée comme ancienne
        this.fraicheurHeures = 3;
        // Les relevés importés de l'API sont supprimés après ce délai
        this.conservationJours = 30;
        // Part du seuil d'alerte appliquée à chaque type de profil (1.0 = seuil complet)
        this.coefficientSportif = 0.80;
        this.coefficientSensible = 0.60;
    }

    public static AirQualityGlobalConfig getInstance() {
        AirQualityGlobalConfig resultat = instance;
        if (resultat == null) {
            synchronized (AirQualityGlobalConfig.class) {
                resultat = instance;
                if (resultat == null) {
                    instance = resultat = new AirQualityGlobalConfig();
                }
            }
        }
        return resultat;
    }

    public int getFenetreAlerteHeures() {
        return fenetreAlerteHeures;
    }

    public int getFraicheurHeures() {
        return fraicheurHeures;
    }

    public int getConservationJours() {
        return conservationJours;
    }

    public double getCoefficientSportif() {
        return coefficientSportif;
    }

    public double getCoefficientSensible() {
        return coefficientSensible;
    }
}
