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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.config.SecurityConfig;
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

    // Un utilisateur ne gère que son propre profil santé (userId du token)
    private static final String MON_PROFIL =
            "@sensitivityCacheServiceImpl.findById(#id).userId == " + SecurityConfig.MON_ID;
    private static final String MON_PROFIL_CACHE =
            "@sensitivityCacheServiceImpl.findById(#cacheId).userId == " + SecurityConfig.MON_ID;
    private static final String MON_USER_ID = "#userId == " + SecurityConfig.MON_ID;
    private static final String MON_DTO = "#dto.userId == " + SecurityConfig.MON_ID;

    private final ISensitivityCacheService sensitivityCacheService;

    @Operation(summary = "Lister les profils santé")
    @ApiResponse(responseCode = "200", description = "Liste des profils santé")
    @PreAuthorize("hasRole('admin')")
    @GetMapping
    public ResponseEntity<List<SensitivityCacheDTO>> findAll() {
        return ResponseEntity.ok(sensitivityCacheService.findAll());
    }

    @Operation(summary = "Consulter un profil santé")
    @ApiResponse(responseCode = "200", description = "Profil santé trouvé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or " + MON_PROFIL)
    @GetMapping("/{id}")
    public ResponseEntity<SensitivityCacheDTO> findById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(sensitivityCacheService.findById(id));
    }

    @Operation(summary = "Créer un profil santé")
    @ApiResponse(responseCode = "201", description = "Profil santé créé")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = "Polluant introuvable")
    @PreAuthorize(MON_DTO)
    @PostMapping
    public ResponseEntity<SensitivityCacheDTO> creer(@Valid @RequestBody SensitivityCacheDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sensitivityCacheService.creer(dto));
    }

    @Operation(summary = "Modifier un profil santé")
    @ApiResponse(responseCode = "200", description = "Profil santé modifié")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize(MON_DTO + " and " + MON_PROFIL)
    @PutMapping("/{id}")
    public ResponseEntity<SensitivityCacheDTO> update(
            @Parameter(description = ID_DESC) @PathVariable Long id,
            @Valid @RequestBody SensitivityCacheDTO dto) {
        return ResponseEntity.ok(sensitivityCacheService.update(id, dto));
    }

    @Operation(summary = "Supprimer un profil santé")
    @ApiResponse(responseCode = "204", description = "Profil santé supprimé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin') or " + MON_PROFIL)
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
    @PreAuthorize(MON_PROFIL_CACHE)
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
    @PreAuthorize(MON_PROFIL_CACHE)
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
    @PreAuthorize("hasRole('admin') or " + MON_USER_ID)
    @GetMapping("/user/{userId}")
    public ResponseEntity<SensitivityCacheDTO> findByUserId(
            @Parameter(description = "Identifiant de l'utilisateur") @PathVariable Long userId) {
        return ResponseEntity.of(sensitivityCacheService.findByUserId(userId));
    }

    // ===================== JPQL =====================

    @Operation(summary = "Nombre de personnes par profil (statistiques anonymes)")
    @ApiResponse(responseCode = "200", description = "Liste des profils et de leur effectif")
    @PreAuthorize("hasRole('admin')")
    @GetMapping("/statistiques")
    public ResponseEntity<List<StatistiqueProfilDTO>> statistiquesParProfil() {
        return ResponseEntity.ok(sensitivityCacheService.statistiquesParProfil());
    }
}
