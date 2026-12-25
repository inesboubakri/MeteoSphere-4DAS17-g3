package tn.esprit.air_et_sante.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.repository.IAirReadingRepository;
import tn.esprit.air_et_sante.service.factory.IndiceStrategyFactory;

import java.util.List;

/**
 * Complete l'indice des releves qui n'en ont pas (lignes inserees hors de l'API).
 * Les indices deja renseignes ne sont jamais modifies.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class IndiceManquantScheduler {

    private final IAirReadingRepository airReadingRepository;
    private final IndiceStrategyFactory indiceStrategyFactory;

    @Scheduled(cron = "0 0 1 * * *")
    @Transactional
    public int completerIndices() {
        List<AirReading> releves = airReadingRepository.trouverRelevesSansIndice();

        for (AirReading releve : releves) {
            releve.setIndice(indiceStrategyFactory.resoudre(ProfilSante.ADULTE_SAIN)
                    .calculerIndice(releve.getPollutant(), releve));
            airReadingRepository.save(releve);
        }

        log.info("[SCHEDULER] {} indice(s) complete(s)", releves.size());
        return releves.size();
    }
}
