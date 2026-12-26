package tn.esprit.air_et_sante.service.impl;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.air_et_sante.domain.TachePlanifiee;
import tn.esprit.air_et_sante.domain.enums.NomTache;
import tn.esprit.air_et_sante.domain.enums.UniteFrequence;
import tn.esprit.air_et_sante.exception.ChampInvalideException;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.repository.ITachePlanifieeRepository;
import tn.esprit.air_et_sante.scheduler.*;
import tn.esprit.air_et_sante.service.ITachePlanifieeService;
import tn.esprit.air_et_sante.web.dto.TachePlanifieeDTO;
import tn.esprit.air_et_sante.web.mapper.TachePlanifieeMapper;

// Pas de transaction sur la classe : une tâche peut attendre longtemps une API externe
@Service
@RequiredArgsConstructor
@Slf4j
public class TachePlanifieeServiceImpl implements ITachePlanifieeService {

    private static final int MAXIMUM_JOURS = 30;

    private final ITachePlanifieeRepository tacheRepository;
    private final TachePlanifieeMapper tacheMapper;
    private final ImportOpenMeteoScheduler importScheduler;
    private final ImportConseilScheduler conseilScheduler;
    private final DepassementSeuilScheduler depassementScheduler;
    private final IndiceManquantScheduler indiceScheduler;
    private final AlerteScheduler alerteScheduler;

    private record Resultat(String texte, boolean reussi) {
    }

    @Override
    public List<TachePlanifieeDTO> findAll() {
        return tacheRepository.findAll().stream().sorted(Comparator.comparing(TachePlanifiee::getNom))
                .map(tacheMapper::toDto).toList();
    }

    @Override
    public TachePlanifieeDTO findByNom(NomTache nom) {
        return tacheMapper.toDto(getTache(nom));
    }

    @Override
    public TachePlanifieeDTO update(NomTache nom, TachePlanifieeDTO dto) {
        TachePlanifiee tache = getTache(nom);
        controler(nom, dto);
        tache.setIntervalle(dto.getIntervalle());
        tache.setUnite(dto.getUnite());
        tache.setHeure(dto.getUnite() == UniteFrequence.JOURS ? dto.getHeure() : null);
        tache.setActive(dto.getActive());
        tache.setProchaineExecution(tache.isActive() ? tache.premiereExecution(maintenant()) : null);
        return tacheMapper.toDto(tacheRepository.save(tache));
    }

    private static void controler(NomTache nom, TachePlanifieeDTO dto) {
        long minutes = dto.getUnite().enMinutes(dto.getIntervalle());
        if (minutes < nom.getMinimumMinutes()) {
            throw new ChampInvalideException("intervalle",
                    "Cette tâche se lance au plus toutes les " + nom.getMinimumMinutes() + " minutes");
        }
        if (minutes > UniteFrequence.JOURS.enMinutes(MAXIMUM_JOURS)) {
            throw new ChampInvalideException("intervalle", MAXIMUM_JOURS + " jours au maximum");
        }
        if (dto.getUnite() == UniteFrequence.JOURS && dto.getHeure() == null) {
            throw new ChampInvalideException("heure", "L'heure est obligatoire pour une fréquence en jours");
        }
    }

    @Override
    public TachePlanifieeDTO executer(NomTache nom) {
        getTache(nom); // 404 si la tâche n'existe pas
        lancer(nom);
        return findByNom(nom);
    }

    @Override
    public void executerTachesDues() {
        LocalDateTime maintenant = maintenant();
        for (TachePlanifiee t : tacheRepository.findByActiveTrueAndProchaineExecutionLessThanEqual(maintenant)) {
            if (tacheRepository.reserver(t.getNom(), t.getProchaineExecution(), t.executionSuivante(maintenant)) == 1) {
                lancer(t.getNom());
            }
        }
    }

    /** Une panne est notée et montrée à l'administrateur ; les autres tâches continuent. */
    private void lancer(NomTache nom) {
        Resultat resultat;
        try {
            resultat = new Resultat(travail(nom), true);
        } catch (RuntimeException e) {
            log.warn("[SCHEDULER] {} a echoue : {}", nom, e.getMessage());
            resultat = new Resultat("Échec : un service ne répond pas. Nouvel essai à la prochaine exécution.", false);
        }
        tacheRepository.noterResultat(nom, maintenant(), resultat.texte(), resultat.reussi());
    }

    private String travail(NomTache nom) {
        return switch (nom) {
            case IMPORT_OPEN_METEO -> {
                int total = importScheduler.importer();
                yield total == 0 ? "Les zones sont déjà à jour." : total + " relevé(s) ajouté(s).";
            }
            case IMPORT_CONSEILS -> {
                int total = conseilScheduler.importer();
                yield total == 0 ? "Aucun nouveau conseil." : total + " conseil(s) ajouté(s).";
            }
            case DEPASSEMENTS_SEUIL -> depassementScheduler.alerterDepassements()
                    + " dépassement(s) de seuil sur les dernières 24 heures.";
            case INDICES_MANQUANTS -> indiceScheduler.completerIndices() + " indice(s) manquant(s) calculé(s).";
            case RELANCE_EMAILS -> alerteScheduler.relancer() + " email(s) relancé(s).";
            case SUPPRESSION_ANCIENS -> importScheduler.supprimerAnciens() + " ancien(s) relevé(s) supprimé(s).";
        };
    }

    private TachePlanifiee getTache(NomTache nom) {
        return tacheRepository.findById(nom).orElseThrow(() -> new ResourceNotFoundException("Tâche", nom));
    }

    private static LocalDateTime maintenant() {
        return LocalDateTime.now(ZoneId.systemDefault());
    }
}
