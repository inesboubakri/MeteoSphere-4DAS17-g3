package tn.esprit.air_et_sante.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.enums.OrigineZone;
import tn.esprit.air_et_sante.domain.enums.TypeZone;

public interface IAirZoneRepository extends JpaRepository<AirZone, Long> {

    List<AirZone> findByType(TypeZone type);

    List<AirZone> findByNomContainingIgnoreCase(String nom);

    List<AirZone> findByNomIgnoreCase(String nom);

    List<AirZone> findByProprietaireId(Long proprietaireId);

    boolean existsByOrigine(OrigineZone origine);
}
