package tn.esprit.air_et_sante.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.air_et_sante.domain.Alerte;
import tn.esprit.air_et_sante.domain.enums.StatutAlerte;

public interface IAlerteRepository extends JpaRepository<Alerte, Long> {

    List<Alerte> findTop20ByUserIdOrderByDateCreationDesc(Long userId);

    List<Alerte> findTop200ByOrderByDateCreationDesc();

    List<Alerte> findByStatut(StatutAlerte statut);

    /** Réserve la ligne : deux instances ne peuvent pas envoyer le même email. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Alerte a WHERE a.idAlerte = :id")
    Optional<Alerte> reserver(@Param("id") Long id);

    @Modifying
    @Query("UPDATE Alerte a SET a.lue = true WHERE a.userId = :userId AND a.lue = false")
    void marquerLues(@Param("userId") Long userId);
}
