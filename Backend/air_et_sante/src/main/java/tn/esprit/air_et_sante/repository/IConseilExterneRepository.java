package tn.esprit.air_et_sante.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.air_et_sante.domain.ConseilExterne;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.SituationSante;
import tn.esprit.air_et_sante.domain.enums.StatutConseil;

public interface IConseilExterneRepository extends JpaRepository<ConseilExterne, Long> {

    List<ConseilExterne> findAllByOrderByIdConseil();

    boolean existsByProfilAndSituationAndTexteOriginal(ProfilSante profil, SituationSante situation, String texteOriginal);

    @Query("""
            SELECT c FROM ConseilExterne c
            WHERE c.statut <> :masque AND (c.profil = :profil OR c.situation IN :situations)
            ORDER BY c.idConseil
            """)
    List<ConseilExterne> pourPersonne(@Param("profil") ProfilSante profil,
                                      @Param("situations") Collection<SituationSante> situations,
                                      @Param("masque") StatutConseil masque);
}
