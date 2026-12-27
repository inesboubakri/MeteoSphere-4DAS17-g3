package tn.esprit.stations.domain;

/** Chaque type a son unité, ses valeurs possibles et le nom utilisé dans measurement.received. */
public enum TypeCapteur {
    TEMPERATURE("temperature", "°C", -30, 60),
    HUMIDITE("humidity", "%", 0, 100),
    VENT("wind_speed", "km/h", 0, 250),
    PRESSION("pressure", "hPa", 850, 1085),
    PLUIE("precipitation", "mm", 0, 500),
    PARTICULES_FINES("pm25", "µg/m3", 0, 1000),
    SO2("so2", "µg/m3", 0, 5000),
    NO2("no2", "µg/m3", 0, 5000),
    CO("co", "µg/m3", 0, 100_000),
    CO2("co2", "ppm", 300, 10_000);

    public final String evenement;
    public final String unite;
    public final double min;
    public final double max;

    TypeCapteur(String evenement, String unite, double min, double max) {
        this.evenement = evenement;
        this.unite = unite;
        this.min = min;
        this.max = max;
    }

    public boolean plausible(double valeur) {
        return valeur >= min && valeur <= max; // faux aussi pour NaN
    }
}
