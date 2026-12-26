package tn.esprit.air_et_sante.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.air_et_sante.domain.TachePlanifiee;
import tn.esprit.air_et_sante.domain.enums.NomTache;

public interface ITachePlanifieeRepository extends JpaRepository<TachePlanifiee, NomTache> {

    List<TachePlanifiee> findByActiveTrueAndProchaineExecutionLessThanEqual(LocalDateTime date);

    /** Renvoie 1 pour une seule instance : les autres ne trouvent plus l'heure prévue et ne font rien. */
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE TachePlanifiee t SET t.prochaineExecution = :suivante
            WHERE t.nom = :nom AND t.active = true AND t.prochaineExecution = :prevue
            """)
    int reserver(@Param("nom") NomTache nom, @Param("prevue") LocalDateTime prevue, @Param("suivante") LocalDateTime suivante);

    /** Ne touche pas à la fréquence : l'administrateur a pu la changer pendant l'exécution. */
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE TachePlanifiee t SET t.derniereExecution = :date, t.dernierResultat = :resultat, t.derniereReussie = :reussie
            WHERE t.nom = :nom
            """)
    void noterResultat(@Param("nom") NomTache nom, @Param("date") LocalDateTime date,
                       @Param("resultat") String resultat, @Param("reussie") boolean reussie);
}
