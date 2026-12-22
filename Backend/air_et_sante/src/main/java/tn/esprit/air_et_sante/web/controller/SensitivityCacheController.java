package tn.esprit.air_et_sante.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.service.ISensitivityCacheService;
import tn.esprit.air_et_sante.web.dto.SensitivityCacheDTO;
import tn.esprit.air_et_sante.web.dto.StatistiqueProfilDTO;

@Tag(name = "Profils santé", description = "Gestion des profils santé des utilisateurs")
@RestController
@RequestMapping("/sensitivity-caches")
@RequiredArgsConstructor
public class SensitivityCacheController {

    private static final String ID_DESC = "Identifiant du profil santé";
    private static final String NOT_FOUND = "Profil santé introuvable";
    private static final String INVALID = "Données invalides";

    private final ISensitivityCacheService sensitivityCacheService;

    @Operation(summary = "Lister les profils santé")
    @ApiResponse(responseCode = "200", description = "Liste des profils santé")
    @GetMapping
    public ResponseEntity<List<SensitivityCacheDTO>> findAll() {
        return ResponseEntity.ok(sensitivityCacheService.findAll());
    }

    @Operation(summary = "Consulter un profil santé")
    @ApiResponse(responseCode = "200", description = "Profil santé trouvé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public ResponseEntity<SensitivityCacheDTO> findById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(sensitivityCacheService.findById(id));
    }

    @Operation(summary = "Créer un profil santé")
    @ApiResponse(responseCode = "201", description = "Profil santé créé")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = "Polluant introuvable")
    @PostMapping
    public ResponseEntity<SensitivityCacheDTO> creer(@Valid @RequestBody SensitivityCacheDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sensitivityCacheService.creer(dto));
    }

    @Operation(summary = "Modifier un profil santé")
    @ApiResponse(responseCode = "200", description = "Profil santé modifié")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PutMapping("/{id}")
    public ResponseEntity<SensitivityCacheDTO> update(
            @Parameter(description = ID_DESC) @PathVariable Long id,
            @Valid @RequestBody SensitivityCacheDTO dto) {
        return ResponseEntity.ok(sensitivityCacheService.update(id, dto));
    }

    @Operation(summary = "Supprimer un profil santé")
    @ApiResponse(responseCode = "204", description = "Profil santé supprimé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        sensitivityCacheService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ===================== Affectation / désaffectation =====================

    @Operation(summary = "Ajouter un polluant surveillé à un profil")
    @ApiResponse(responseCode = "204", description = "Polluant ajouté")
    @ApiResponse(responseCode = "400", description = "Polluant déjà rattaché")
    @ApiResponse(responseCode = "404", description = "Profil santé ou polluant introuvable")
    @PutMapping("/{cacheId}/affecter-polluant/{pollutantId}")
    public ResponseEntity<Void> affecterPolluantAProfil(
            @Parameter(description = ID_DESC) @PathVariable Long cacheId,
            @Parameter(description = "Identifiant du polluant") @PathVariable Long pollutantId) {
        sensitivityCacheService.affecterPolluantAProfil(cacheId, pollutantId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Retirer un polluant surveillé d'un profil")
    @ApiResponse(responseCode = "204", description = "Polluant retiré")
    @ApiResponse(responseCode = "400", description = "Polluant non rattaché")
    @ApiResponse(responseCode = "404", description = "Profil santé ou polluant introuvable")
    @PutMapping("/{cacheId}/desaffecter-polluant/{pollutantId}")
    public ResponseEntity<Void> desaffecterPolluantDeProfil(
            @Parameter(description = ID_DESC) @PathVariable Long cacheId,
            @Parameter(description = "Identifiant du polluant") @PathVariable Long pollutantId) {
        sensitivityCacheService.desaffecterPolluantDeProfil(cacheId, pollutantId);
        return ResponseEntity.noContent().build();
    }

    // ===================== Query Methods =====================

    @Operation(summary = "Profil santé d'un utilisateur")
    @ApiResponse(responseCode = "200", description = "Profil santé trouvé")
    @ApiResponse(responseCode = "404", description = "L'utilisateur n'a pas de profil santé")
    @GetMapping("/user/{userId}")
    public ResponseEntity<SensitivityCacheDTO> findByUserId(
            @Parameter(description = "Identifiant de l'utilisateur") @PathVariable Long userId) {
        return ResponseEntity.of(sensitivityCacheService.findByUserId(userId));
    }

    // ===================== JPQL =====================

    @Operation(summary = "Nombre de personnes par profil (statistiques anonymes)")
    @ApiResponse(responseCode = "200", description = "Liste des profils et de leur effectif")
    @GetMapping("/statistiques")
    public ResponseEntity<List<StatistiqueProfilDTO>> statistiquesParProfil() {
        return ResponseEntity.ok(sensitivityCacheService.statistiquesParProfil());
    }
}
