package tn.esprit.air_et_sante.web.dto;

import java.util.List;

// JSON attendu par l'API Gemini
public record GeminiRequest(Contenu systemInstruction, List<Contenu> contents, Reglages generationConfig) {

    public record Contenu(String role, List<Partie> parts) {
        public static Contenu de(String role, String texte) {
            return new Contenu(role, List.of(new Partie(texte)));
        }
    }

    public record Partie(String text) {
    }

    public record Reglages(double temperature, int maxOutputTokens) {
    }
}
