package tn.esprit.prevision.web.dto;

import java.util.List;

/** Détail du calcul d'une température : valeur retenue, avis de chaque modèle et écart entre le plus chaud et le plus froid. */
public record ConsensusDTO(Double valeur, Double ecart, boolean fiable, List<Avis> modeles) {

    /** poids en % ; erreurMoyenne en °C, null tant que le modèle n'a pas été comparé à une mesure. */
    public record Avis(String modele, Double temperature, Double poids, Double erreurMoyenne) {
    }
}
