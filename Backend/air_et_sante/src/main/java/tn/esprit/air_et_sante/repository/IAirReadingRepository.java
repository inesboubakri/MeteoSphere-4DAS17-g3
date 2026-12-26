package tn.esprit.air_et_sante.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;
import tn.esprit.air_et_sante.web.dto.PollutionMoyenneZoneDTO;
import tn.esprit.air_et_sante.web.dto.SyntheseZoneDTO;
import tn.esprit.air_et_sante.web.dto.TopZonePollueeDTO;

public interface IAirReadingRepository extends JpaRepository<AirReading, Long> {

    // ===================== Query Methods =====================

    List<AirReading> findByAirZone_IdZoneOrderByDateMesureDesc(Long zoneId);

    Page<AirReading> findByIndice(IndiceQualiteAir indice, Pageable pageable);

    Optional<AirReading> findFirstByAirZone_IdZoneAndPollutant_IdPollutantOrderByDateMesureDesc(
            Long zoneId, Long pollutantId);

    // ===================== JPQL : recherche =====================
    @Query("""
            SELECT r FROM AirReading r
            WHERE r.airZone.idZone = :zoneId
              AND r.pollutant.idPollutant = :pollutantId
              AND r.dateMesure BETWEEN :dateDebut AND :dateFin
            ORDER BY r.dateMesure
            """)
    List<AirReading> rechercherReleves(
            @Param("zoneId") Long zoneId,
            @Param("pollutantId") Long pollutantId,
            @Param("dateDebut") LocalDateTime dateDebut,
            @Param("dateFin") LocalDateTime dateFin);

    /*
     * Dernier relevé de chaque polluant dans une zone.
     * À date égale, le plus grand identifiant l'emporte.
     */
    @Query("""
            SELECT r FROM AirReading r
            WHERE r.airZone.idZone = :zoneId
              AND NOT EXISTS (
                  SELECT r2 FROM AirReading r2
                  WHERE r2.airZone = r.airZone
                    AND r2.pollutant = r.pollutant
                    AND (r2.dateMesure > r.dateMesure
                         OR (r2.dateMesure = r.dateMesure AND r2.idReading > r.idReading)))
            ORDER BY r.pollutant.symbole
            """)
    List<AirReading> derniersReleves(@Param("zoneId") Long zoneId);

    // ===================== JPQL : agrégation =====================
    @Query("""
            SELECT new tn.esprit.air_et_sante.web.dto.PollutionMoyenneZoneDTO(
                       z.idZone, z.nom, p.idPollutant, p.symbole, AVG(r.concentration))
            FROM AirReading r
                 JOIN r.airZone z
                 JOIN r.pollutant p
            GROUP BY z.idZone, z.nom, p.idPollutant, p.symbole
            ORDER BY z.nom, p.symbole
            """)
    List<PollutionMoyenneZoneDTO> pollutionMoyenneParZone();

    /** Moyenne, maximum et nombre de relevés par zone et par polluant, depuis une date. */
    @Query("""
            SELECT new tn.esprit.air_et_sante.web.dto.SyntheseZoneDTO(
                       z.idZone, z.nom, p.idPollutant, p.symbole, p.unite, p.seuilAlerte,
                       AVG(r.concentration), MAX(r.concentration), COUNT(r))
            FROM AirReading r
                 JOIN r.airZone z
                 JOIN r.pollutant p
            WHERE r.dateMesure >= :depuis
            GROUP BY z.idZone, z.nom, p.idPollutant, p.symbole, p.unite, p.seuilAlerte
            ORDER BY z.nom, p.symbole
            """)
    List<SyntheseZoneDTO> synthese(@Param("depuis") LocalDateTime depuis);

    /*
     * Zones classées par nombre de dépassements du seuil d'alerte (ordre décroissant).
     * Le Pageable limite le résultat (PageRequest.of(0, 5) => top 5).
     */
    @Query("""
            SELECT new tn.esprit.air_et_sante.web.dto.TopZonePollueeDTO(
                       z.idZone, z.nom, COUNT(r))
            FROM AirReading r
                 JOIN r.airZone z
                 JOIN r.pollutant p
            WHERE r.concentration > p.seuilAlerte
            GROUP BY z.idZone, z.nom
            ORDER BY COUNT(r) DESC
            """)
    List<TopZonePollueeDTO> topZonesPolluees(Pageable pageable);

    /** Dernier relevé de chaque polluant, pour toutes les zones. */
    @Query("""
            SELECT r FROM AirReading r JOIN FETCH r.airZone JOIN FETCH r.pollutant
            WHERE NOT EXISTS (
                  SELECT r2 FROM AirReading r2
                  WHERE r2.airZone = r.airZone
                    AND r2.pollutant = r.pollutant
                    AND (r2.dateMesure > r.dateMesure
                         OR (r2.dateMesure = r.dateMesure AND r2.idReading > r.idReading)))
            """)
    List<AirReading> derniersRelevesToutesZones();

    // ===================== Schedulers =====================
    List<AirReading> findBySourceAndDateMesureGreaterThanEqual(SourceReleve source, LocalDateTime depuis);

    @Modifying
    @Query("DELETE FROM AirReading r WHERE r.source = :source AND r.dateMesure < :avant")
    int supprimerAvant(@Param("source") SourceReleve source, @Param("avant") LocalDateTime avant);

    /**
     * Verrou PostgreSQL partagé par toutes les instances, rendu à la fin de la transaction.
     * La deuxième instance attend, puis voit ce que la première a enregistré.
     */
    @Query(value = "SELECT CAST(pg_advisory_xact_lock(:cle) AS text)", nativeQuery = true)
    String attendreVerrou(@Param("cle") long cle);

    @Query("SELECT r FROM AirReading r JOIN FETCH r.airZone JOIN FETCH r.pollutant p " +
            "WHERE r.dateMesure >= :depuis AND r.concentration > p.seuilAlerte")
    List<AirReading> trouverDepassementsDepuis(
            @Param("depuis") LocalDateTime depuis
    );

    @Query("SELECT r FROM AirReading r JOIN FETCH r.pollutant p " +
            "WHERE r.indice IS NULL AND r.concentration IS NOT NULL AND p.seuilAlerte > 0")
    List<AirReading> trouverRelevesSansIndice();
}
