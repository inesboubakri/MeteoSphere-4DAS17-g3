package tn.esprit.air_et_sante.config;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import tn.esprit.air_et_sante.repository.IAirZoneRepository;
import tn.esprit.air_et_sante.repository.IPollutantRepository;

@Component
public class AirEtSanteHealthIndicator implements HealthIndicator {

    private final IAirZoneRepository airZoneRepository;
    private final IPollutantRepository pollutantRepository;

    public AirEtSanteHealthIndicator(IAirZoneRepository airZoneRepository, IPollutantRepository pollutantRepository) {
        this.airZoneRepository = airZoneRepository;
        this.pollutantRepository = pollutantRepository;
    }

    @Override
    public Health health() {
        try {
            return Health.up()
                    .withDetail("zones", airZoneRepository.count())
                    .withDetail("polluants", pollutantRepository.count())
                    .build();
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
