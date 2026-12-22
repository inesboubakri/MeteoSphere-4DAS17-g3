package tn.esprit.air_et_sante.service.factory;

import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.service.strategy.IIndiceStrategy;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Selectionne dynamiquement la IIndiceStrategy adaptee a un profil sante.
 * Toutes les implementations Spring de IIndiceStrategy
 * sont injectees automatiquement (Map<code, strategy>).
 */
@Component
public class IndiceStrategyFactory {

    private final Map<String, IIndiceStrategy> strategies;

    public IndiceStrategyFactory(List<IIndiceStrategy> strategyList) {
        this.strategies = strategyList.stream()
                .collect(Collectors.toMap(IIndiceStrategy::getCode, Function.identity()));
    }

    public IIndiceStrategy resoudre(ProfilSante profil) {
        return switch (profil) {
            case ASTHMATIQUE, ENFANT, PERSONNE_AGEE -> strategies.get("SENSIBLE");
            case SPORTIF -> strategies.get("SPORTIF");
            case ADULTE_SAIN -> strategies.get("STANDARD");
        };
    }
}
