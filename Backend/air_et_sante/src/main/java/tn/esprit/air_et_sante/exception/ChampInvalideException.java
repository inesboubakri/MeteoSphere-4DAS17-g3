package tn.esprit.air_et_sante.exception;

import java.util.Map;
import lombok.Getter;

/** Règle métier non respectée sur un champ précis : Angular affiche le message sous ce champ. */
@Getter
public class ChampInvalideException extends IllegalArgumentException {

    private final transient Map<String, String> erreurs;

    public ChampInvalideException(String champ, String message) {
        this(Map.of(champ, message));
    }

    public ChampInvalideException(Map<String, String> erreurs) {
        super(String.join(" · ", erreurs.values()));
        this.erreurs = erreurs;
    }
}
