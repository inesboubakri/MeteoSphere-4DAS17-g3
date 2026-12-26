package tn.esprit.air_et_sante.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.air_et_sante.domain.AlerteAbonnement;

public interface IAlerteAbonnementRepository extends JpaRepository<AlerteAbonnement, Long> {

    @Query("SELECT a FROM AlerteAbonnement a JOIN FETCH a.zone")
    List<AlerteAbonnement> tousAvecZone();

    @Query("SELECT a FROM AlerteAbonnement a JOIN FETCH a.zone WHERE a.userId = :userId ORDER BY a.zone.nom")
    List<AlerteAbonnement> deLUtilisateur(@Param("userId") Long userId);

    Optional<AlerteAbonnement> findByUserIdAndZone_IdZone(Long userId, Long zoneId);

    Optional<AlerteAbonnement> findByJeton(String jeton);
}
