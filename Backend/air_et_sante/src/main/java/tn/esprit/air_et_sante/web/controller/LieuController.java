package tn.esprit.air_et_sante.web.controller;

import jakarta.validation.constraints.Size;
import tn.esprit.air_et_sante.web.dto.VerificationZoneDTO;
import tn.esprit.air_et_sante.web.dto.LieuDTO;
import tn.esprit.air_et_sante.service.IAirZoneService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.service.ILieuService;
import tn.esprit.air_et_sante.web.dto.PointDTO;
import tn.esprit.air_et_sante.web.dto.SourceProcheDTO;

@Tag(name = "Lieux", description = "Qualité de l'air et sources possibles n'importe où dans le monde")
@RestController
@RequiredArgsConstructor
public class LieuController {

    private static final String ID_OSM = "(node|way|relation)/\\d{1,20}";

    private final ILieuService lieuService;
    private final IAirZoneService airZoneService;

    @Operation(summary = "Qualité de l'air à un endroit de la carte", description = "Rien n'est enregistré")
    @GetMapping("/air-zones/point")
    public ResponseEntity<PointDTO> decrire(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") Double longitude) {
        return ResponseEntity.ok(lieuService.decrire(latitude, longitude));
    }

    @Operation(summary = "Vrais lieux qui portent ce nom", description = "Aide à la saisie d'une zone (Open-Meteo Geocoding)")
    @PreAuthorize("hasRole('admin')")
    @GetMapping("/air-zones/lieux")
    public ResponseEntity<List<LieuDTO>> chercher(@RequestParam @Size(min = 2, max = 100) String nom) {
        return ResponseEntity.ok(lieuService.chercher(nom));
    }

    @Operation(summary = "Contrôler une zone avant de l'enregistrer", description = "Doublon, lieu réel, point en mer. Rien n'est enregistré")
    @PreAuthorize("hasRole('admin')")
    @GetMapping("/air-zones/verification")
    public ResponseEntity<VerificationZoneDTO> verifier(
            @RequestParam(required = false) Long id,
            @RequestParam @Size(min = 3, max = 100) String nom,
            @RequestParam @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") Double longitude) {
        return ResponseEntity.ok(airZoneService.verifier(id, nom, latitude, longitude));
    }

    @Operation(summary = "Sources possibles de pollution à moins de 10 km")
    @GetMapping("/pollution-sources/proches")
    public ResponseEntity<List<SourceProcheDTO>> sourcesProches(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") Double longitude) {
        return ResponseEntity.ok(lieuService.sourcesProches(latitude, longitude, false));
    }

    @Operation(summary = "Mêmes sources, avec celles que l'administrateur a masquées")
    @PreAuthorize("hasRole('admin')")
    @GetMapping("/pollution-sources/proches/toutes")
    public ResponseEntity<List<SourceProcheDTO>> toutesLesSourcesProches(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") Double longitude) {
        return ResponseEntity.ok(lieuService.sourcesProches(latitude, longitude, true));
    }

    @Operation(summary = "Ne plus proposer une source")
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/pollution-sources/masquees")
    public ResponseEntity<Void> masquer(@RequestParam @Pattern(regexp = ID_OSM) String osmId) {
        lieuService.masquer(osmId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Proposer de nouveau une source masquée")
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/pollution-sources/masquees")
    public ResponseEntity<Void> afficher(@RequestParam @Pattern(regexp = ID_OSM) String osmId) {
        lieuService.afficher(osmId);
        return ResponseEntity.noContent().build();
    }
}
