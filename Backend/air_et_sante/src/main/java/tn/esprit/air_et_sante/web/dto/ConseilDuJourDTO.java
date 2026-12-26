package tn.esprit.air_et_sante.web.dto;

import java.util.List;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.SituationSante;

/** Conseils pour le niveau actuel seulement. profilDefini = false : conseils donnés pour un adulte sain. */
public record ConseilDuJourDTO(ProfilSante profil, boolean profilDefini, Integer age, IndiceQualiteAir niveau, String polluant,
                               List<Message> messages) {

    /** Les critères remplis disent pourquoi le conseil est donné ; aucun critère : conseil général. */
    public record Message(String texte, String source, ProfilSante profil, SituationSante situation,
                          Integer ageMin, Integer ageMax, String polluant) {
        public boolean general() {
            return profil == null && situation == null && ageMin == null && ageMax == null && polluant == null;
        }
    }
}
