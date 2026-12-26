package tn.esprit.air_et_sante.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.domain.enums.NomTache;
import tn.esprit.air_et_sante.service.ITachePlanifieeService;
import tn.esprit.air_et_sante.web.dto.TachePlanifieeDTO;

@Tag(name = "Tâches planifiées", description = "Fréquence des schedulers, modifiable sans redémarrer (administrateur)")
@RestController
@RequestMapping("/scheduled-tasks")
@PreAuthorize("hasRole('admin')")
@RequiredArgsConstructor
public class TachePlanifieeController {

    private static final String NOM_DESC = "Nom de la tâche";
    private static final String NOT_FOUND = "Tâche introuvable";
    private static final String FORBIDDEN = "Réservé à l'administrateur";

    private final ITachePlanifieeService tachePlanifieeService;

    @Operation(summary = "Lister les tâches planifiées", description = "Fréquence, prochaine exécution et dernier résultat")
    @ApiResponse(responseCode = "200", description = "Liste des tâches")
    @ApiResponse(responseCode = "403", description = FORBIDDEN)
    @GetMapping
    public ResponseEntity<List<TachePlanifieeDTO>> findAll() {
        return ResponseEntity.ok(tachePlanifieeService.findAll());
    }

    @Operation(summary = "Consulter une tâche planifiée")
    @ApiResponse(responseCode = "200", description = "Tâche trouvée")
    @ApiResponse(responseCode = "403", description = FORBIDDEN)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{nom}")
    public ResponseEntity<TachePlanifieeDTO> findByNom(@Parameter(description = NOM_DESC) @PathVariable NomTache nom) {
        return ResponseEntity.ok(tachePlanifieeService.findByNom(nom));
    }

    @Operation(summary = "Changer la fréquence d'une tâche",
            description = "Exemples : toutes les 10 MINUTES, toutes les 10 HEURES, tous les 1 JOURS à 07:00. Pris en compte en moins d'une minute")
    @ApiResponse(responseCode = "200", description = "Fréquence modifiée, avec la prochaine exécution")
    @ApiResponse(responseCode = "400", description = "Fréquence invalide : un message par champ")
    @ApiResponse(responseCode = "403", description = FORBIDDEN)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PutMapping("/{nom}")
    public ResponseEntity<TachePlanifieeDTO> update(@Parameter(description = NOM_DESC) @PathVariable NomTache nom,
                                                    @Valid @RequestBody TachePlanifieeDTO dto) {
        return ResponseEntity.ok(tachePlanifieeService.update(nom, dto));
    }

    @Operation(summary = "Lancer une tâche maintenant", description = "La prochaine exécution prévue ne change pas")
    @ApiResponse(responseCode = "200", description = "Tâche lancée : voir dernierResultat et derniereReussie")
    @ApiResponse(responseCode = "403", description = FORBIDDEN)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PostMapping("/{nom}/execution")
    public ResponseEntity<TachePlanifieeDTO> executer(@Parameter(description = NOM_DESC) @PathVariable NomTache nom) {
        return ResponseEntity.ok(tachePlanifieeService.executer(nom));
    }
}
