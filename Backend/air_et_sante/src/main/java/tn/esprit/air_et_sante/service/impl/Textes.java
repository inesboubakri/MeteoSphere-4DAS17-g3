package tn.esprit.air_et_sante.service.impl;

import java.text.Normalizer;
import java.util.Locale;

/** Compare deux textes sans tenir compte des accents, des majuscules ni de la ponctuation. */
final class Textes {

    private Textes() {
    }

    /** « Gabès - Zone » devient « gabes zone ». */
    static String simplifier(String texte) {
        return texte == null ? "" : Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\d]+", " ").trim();
    }

    static boolean pareils(String a, String b) {
        return simplifier(a).equals(simplifier(b));
    }
}
