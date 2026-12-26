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
import tn.esprit.air_et_sante.service.IConseilExterneService;
import tn.esprit.air_et_sante.web.dto.ConseilExterneDTO;

@Tag(name = "Conseils officiels", description = "Conseils par profil lus dans les API du CDC et de MyHealthfinder, traduits en français")
@RestController
@RequestMapping("/health-advices/externes")
@RequiredArgsConstructor
public class ConseilExterneController {

    private static final String ID_DESC = "Identifiant du conseil officiel";
    private static final String NOT_FOUND = "Conseil introuvable";
    private static final String FORBIDDEN = "Réservé à l'administrateur";

    private final IConseilExterneService conseilExterneService;

    @Operation(summary = "Mes conseils officiels", description = "Selon le profil et les situations de l'utilisateur connecté ; vide sans profil")
    @ApiResponse(responseCode = "200", description = "Liste des conseils non masqués")
    @GetMapping("/pour-moi")
    public ResponseEntity<List<ConseilExterneDTO>> pourMoi() {
        return ResponseEntity.ok(conseilExterneService.pourMoi());
    }

    @Operation(summary = "Lister tous les conseils officiels", description = "Avec ceux qui sont masqués")
    @ApiResponse(responseCode = "200", description = "Liste des conseils")
    @ApiResponse(responseCode = "403", description = FORBIDDEN)
    @PreAuthorize("hasRole('admin')")
    @GetMapping
    public ResponseEntity<List<ConseilExterneDTO>> findAll() {
        return ResponseEntity.ok(conseilExterneService.findAll());
    }

    @Operation(summary = "Consulter un conseil officiel")
    @ApiResponse(responseCode = "200", description = "Conseil trouvé")
    @ApiResponse(responseCode = "403", description = FORBIDDEN)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @GetMapping("/{id}")
    public ResponseEntity<ConseilExterneDTO> findById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(conseilExterneService.findById(id));
    }

    @Operation(summary = "Corriger ou vérifier un conseil officiel", description = "Seuls le texte français et le statut changent")
    @ApiResponse(responseCode = "200", description = "Conseil modifié")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @ApiResponse(responseCode = "403", description = FORBIDDEN)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public ResponseEntity<ConseilExterneDTO> update(@Parameter(description = ID_DESC) @PathVariable Long id,
                                                    @Valid @RequestBody ConseilExterneDTO dto) {
        return ResponseEntity.ok(conseilExterneService.update(id, dto));
    }

    @Operation(summary = "Masquer un conseil officiel", description = "Il n'est plus montré et ne revient pas au prochain import")
    @ApiResponse(responseCode = "204", description = "Conseil masqué")
    @ApiResponse(responseCode = "403", description = FORBIDDEN)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> masquer(@Parameter(description = ID_DESC) @PathVariable Long id) {
        conseilExterneService.masquer(id);
        return ResponseEntity.noContent().build();
    }
}
