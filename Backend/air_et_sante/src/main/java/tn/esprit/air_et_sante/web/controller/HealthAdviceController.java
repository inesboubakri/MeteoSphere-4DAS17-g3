package tn.esprit.air_et_sante.web.controller;

import tn.esprit.air_et_sante.web.dto.ConseilDuJourDTO;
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
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.service.IHealthAdviceService;
import tn.esprit.air_et_sante.web.dto.ConseilPersonnaliseDTO;
import tn.esprit.air_et_sante.web.dto.HealthAdviceDTO;

@Tag(name = "Conseils santé", description = "Gestion des conseils santé")
@RestController
@RequestMapping("/health-advices")
@RequiredArgsConstructor
public class HealthAdviceController {

    private static final String ID_DESC = "Identifiant du conseil santé";
    private static final String NOT_FOUND = "Conseil santé introuvable";
    private static final String INVALID = "Données invalides";

    private final IHealthAdviceService healthAdviceService;

    @Operation(summary = "Lister les conseils santé")
    @ApiResponse(responseCode = "200", description = "Liste des conseils santé")
    @GetMapping
    public ResponseEntity<List<HealthAdviceDTO>> findAll() {
        return ResponseEntity.ok(healthAdviceService.findAll());
    }

    @Operation(summary = "Consulter un conseil santé")
    @ApiResponse(responseCode = "200", description = "Conseil santé trouvé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public ResponseEntity<HealthAdviceDTO> findById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(healthAdviceService.findById(id));
    }

    @Operation(summary = "Créer un conseil santé")
    @ApiResponse(responseCode = "201", description = "Conseil santé créé")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = "Polluant introuvable")
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    public ResponseEntity<HealthAdviceDTO> creer(@Valid @RequestBody HealthAdviceDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(healthAdviceService.creer(dto));
    }

    @Operation(summary = "Modifier un conseil santé")
    @ApiResponse(responseCode = "200", description = "Conseil santé modifié")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public ResponseEntity<HealthAdviceDTO> update(
            @Parameter(description = ID_DESC) @PathVariable Long id,
            @Valid @RequestBody HealthAdviceDTO dto) {
        return ResponseEntity.ok(healthAdviceService.update(id, dto));
    }

    @Operation(summary = "Supprimer un conseil santé")
    @ApiResponse(responseCode = "204", description = "Conseil santé supprimé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        healthAdviceService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ===================== Query Methods =====================

    @Operation(summary = "Conseils liés à un polluant")
    @ApiResponse(responseCode = "200", description = "Liste des conseils")
    @GetMapping("/polluant/{pollutantId}")
    public ResponseEntity<List<HealthAdviceDTO>> findByPollutant(
            @Parameter(description = "Identifiant du polluant") @PathVariable Long pollutantId) {
        return ResponseEntity.ok(healthAdviceService.findByPollutant(pollutantId));
    }

    @Operation(summary = "Conseils pour un niveau et un profil")
    @ApiResponse(responseCode = "200", description = "Liste des conseils")
    @GetMapping("/recherche")
    public ResponseEntity<List<HealthAdviceDTO>> findByNiveauAndProfil(
            @RequestParam IndiceQualiteAir niveau,
            @RequestParam ProfilSante profil) {
        return ResponseEntity.ok(healthAdviceService.findByNiveauAndProfil(niveau, profil));
    }

    @Operation(summary = "Conseils du jour dans une zone", description = "Pour le niveau actuel et le profil de l'utilisateur connecté")
    @GetMapping("/du-jour")
    public ResponseEntity<ConseilDuJourDTO> conseilDuJour(@RequestParam Long zoneId) {
        return ResponseEntity.ok(healthAdviceService.conseilDuJour(zoneId));
    }

    @Operation(summary = "Conseils adaptés au profil santé d'un utilisateur dans une zone")
    @ApiResponse(responseCode = "200", description = "Niveau et conseils pour chaque polluant mesuré")
    @ApiResponse(responseCode = "404", description = "Profil santé ou zone introuvable")
    @PreAuthorize("hasRole('admin') or #userId == " + SecurityConfig.MON_ID)
    @GetMapping("/personnalises")
    public ResponseEntity<List<ConseilPersonnaliseDTO>> conseilsPersonnalises(
            @RequestParam Long userId,
            @RequestParam Long zoneId) {
        return ResponseEntity.ok(healthAdviceService.conseilsPersonnalises(userId, zoneId));
    }
}
