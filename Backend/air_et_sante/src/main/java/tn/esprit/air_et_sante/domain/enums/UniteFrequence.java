package tn.esprit.air_et_sante.domain.enums;

import java.time.temporal.ChronoUnit;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UniteFrequence {
    MINUTES(ChronoUnit.MINUTES), HEURES(ChronoUnit.HOURS), JOURS(ChronoUnit.DAYS);

    private final ChronoUnit unite;

    public long enMinutes(int intervalle) {
        return unite.getDuration().toMinutes() * intervalle;
    }
}
