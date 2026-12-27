package tn.esprit.signalements_vigilance.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;

/** Chaque microservice ecrit la zone a sa facon : TUN, TUN-01 ou Tunis. Ici on garde toujours le code commun, TUN. */
public final class Zones {

    private static final Map<String, String> CODES = Map.ofEntries(
            Map.entry("ARIANA", "ARI"), Map.entry("BEJA", "BEJ"), Map.entry("BEN AROUS", "BEN"), Map.entry("BIZERTE", "BIZ"),
            Map.entry("DJERBA", "DJE"), Map.entry("GABES", "GAB"), Map.entry("GAFSA", "GAF"), Map.entry("JENDOUBA", "JEN"),
            Map.entry("KAIROUAN", "KAI"), Map.entry("KASSERINE", "KAS"), Map.entry("KEBILI", "KEB"), Map.entry("LE KEF", "KEF"),
            Map.entry("MAHDIA", "MAH"), Map.entry("LA MANOUBA", "MAN"), Map.entry("MEDENINE", "MED"), Map.entry("MONASTIR", "MON"),
            Map.entry("NABEUL", "NAB"), Map.entry("SFAX", "SFX"), Map.entry("SIDI BOUZID", "SID"), Map.entry("SILIANA", "SIL"),
            Map.entry("SOUSSE", "SOU"), Map.entry("TATAOUINE", "TAT"), Map.entry("TOZEUR", "TOZ"), Map.entry("TUNIS", "TUN"),
            Map.entry("ZAGHOUAN", "ZAG"));

    private Zones() {}

    /** TUN-01 et Tunis donnent TUN. Une zone inconnue est gardee telle quelle, sans son numero. */
    public static String code(String zone) {
        if (zone == null) {
            return null;
        }
        String texte = Normalizer.normalize(zone, Normalizer.Form.NFD).replaceAll("\\p{M}", "").trim().toUpperCase(Locale.ROOT);
        return CODES.getOrDefault(texte, texte.replaceFirst("-.*", ""));
    }

    /** Vrai pour une des 25 zones du projet. Les lieux personnels d'Air & Sante n'en font pas partie. */
    public static boolean connue(String code) {
        return code != null && CODES.containsValue(code);
    }
}
