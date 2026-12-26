package tn.esprit.air_et_sante.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import lombok.*;
import tn.esprit.air_et_sante.domain.enums.NomTache;
import tn.esprit.air_et_sante.domain.enums.UniteFrequence;

/** Fréquence d'une tâche automatique, en base : elle change sans redémarrer et vaut pour toutes les instances. */
@Entity
@Table(name = "tache_planifiee")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TachePlanifiee {
    @Id
    @Enumerated(EnumType.STRING)
    private NomTache nom;

    private int intervalle;

    @Enumerated(EnumType.STRING)
    private UniteFrequence unite;

    // Seulement pour une fréquence en jours
    private LocalTime heure;

    private boolean active;

    private LocalDateTime prochaineExecution;
    private LocalDateTime derniereExecution;
    private String dernierResultat;
    private Boolean derniereReussie;

    /** Après un réglage : la prochaine fois que l'heure choisie arrive, ou après un intervalle. */
    public LocalDateTime premiereExecution(LocalDateTime maintenant) {
        LocalDateTime debut = maintenant.truncatedTo(ChronoUnit.SECONDS);
        if (unite != UniteFrequence.JOURS) {
            return debut.plus(intervalle, unite.getUnite());
        }
        LocalDateTime aujourdhui = debut.toLocalDate().atTime(heure);
        return aujourdhui.isAfter(debut) ? aujourdhui : aujourdhui.plusDays(1);
    }

    /** On part de l'heure prévue, pas de l'heure réelle : la tâche ne se décale pas petit à petit. */
    public LocalDateTime executionSuivante(LocalDateTime maintenant) {
        long ecoulees = Math.max(0, ChronoUnit.MINUTES.between(prochaineExecution, maintenant));
        long intervalles = ecoulees / unite.enMinutes(intervalle) + 1;
        LocalDateTime suivante = prochaineExecution.plus(intervalles * intervalle, unite.getUnite());
        return unite == UniteFrequence.JOURS ? suivante.toLocalDate().atTime(heure) : suivante;
    }
}
