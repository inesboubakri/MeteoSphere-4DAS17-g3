package tn.esprit.air_et_sante.service.strategy;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.config.AirQualityGlobalConfig;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.service.factory.IndiceStrategyFactory;

/** Le niveau de l'air est celui du pire polluant, calculé avec la stratégie du profil. */
@Component
@RequiredArgsConstructor
public class CalculNiveauAir {

    private final IndiceStrategyFactory indiceStrategyFactory;

    public Optional<NiveauAir> calculer(Collection<AirReading> releves, ProfilSante profil) {
        IIndiceStrategy strategie = indiceStrategyFactory.resoudre(profil);
        return recents(releves).stream()
                .map(r -> new NiveauAir(strategie.calculerIndice(r.getPollutant(), r), r))
                .filter(n -> n.niveau() != null)
                .max(Comparator.comparing(NiveauAir::niveau).thenComparingDouble(n -> partDuSeuil(n.pire())));
    }

    /** Un vieux relevé isolé ne doit pas masquer des mesures plus récentes. */
    public static List<AirReading> recents(Collection<AirReading> releves) {
        Optional<LocalDateTime> derniere = releves.stream().map(AirReading::getDateMesure)
                .filter(Objects::nonNull).max(Comparator.naturalOrder());
        int heures = AirQualityGlobalConfig.getInstance().getFraicheurHeures();
        return derniere.map(date -> releves.stream()
                .filter(r -> r.getDateMesure() != null && !r.getDateMesure().isBefore(date.minusHours(heures)))
                .toList()).orElse(List.of());
    }

    public static boolean estAncienne(LocalDateTime dateMesure) {
        return dateMesure.isBefore(LocalDateTime.now(ZoneId.systemDefault())
                .minusHours(AirQualityGlobalConfig.getInstance().getFraicheurHeures()));
    }

    public static double partDuSeuil(AirReading releve) {
        Double seuil = releve.getPollutant().getSeuilAlerte();
        return seuil == null || seuil <= 0 || releve.getConcentration() == null ? 0 : releve.getConcentration() / seuil;
    }
}
