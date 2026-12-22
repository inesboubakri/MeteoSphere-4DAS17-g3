package tn.esprit.air_et_sante.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.air_et_sante.domain.Pollutant;

public interface IPollutantRepository extends JpaRepository<Pollutant, Long> {

    // Liste et non Optional : le symbole n'est pas unique en base
    List<Pollutant> findBySymboleIgnoreCase(String symbole);
}
