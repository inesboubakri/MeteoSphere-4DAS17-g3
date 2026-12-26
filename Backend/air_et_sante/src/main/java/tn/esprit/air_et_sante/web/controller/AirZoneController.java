package tn.esprit.air_et_sante.web.controller;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import tn.esprit.air_et_sante.service.IAirReadingService;
import tn.esprit.air_et_sante.web.dto.MaZoneDTO;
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
import tn.esprit.air_et_sante.domain.enums.TypeZone;
import tn.esprit.air_et_sante.service.IAirZoneService;
import tn.esprit.air_et_sante.web.dto.AirZoneDTO;
import tn.esprit.air_et_sante.web.dto.ZoneVentDTO;

@Tag(name = "Zones", description = "Gestion des zones surveillées")
@RestController
@RequestMapping("/air-zones")
@RequiredArgsConstructor
@Slf4j
public class AirZoneController {

    private static final String ID_DESC = "Identifiant de la zone";
    private static final String NOT_FOUND = "Zone introuvable";
    private static final String INVALID = "Données invalides";

    private final IAirZoneService airZoneService;
    private final IAirReadingService airReadingService;

    @Operation(summary = "Lister les zones")
    @ApiResponse(responseCode = "200", description = "Liste des zones")
    @GetMapping
    public ResponseEntity<List<AirZoneDTO>> findAll() {
        return ResponseEntity.ok(airZoneService.findAll());
    }

    @Operation(summary = "Consulter une zone")
    @ApiResponse(responseCode = "200", description = "Zone trouvée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public ResponseEntity<AirZoneDTO> findById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(airZoneService.findById(id));
    }

    @Operation(summary = "Créer une zone")
    @ApiResponse(responseCode = "201", description = "Zone créée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    public ResponseEntity<AirZoneDTO> creer(@Valid @RequestBody AirZoneDTO dto) {
        AirZoneDTO zone = airZoneService.creer(dto);
        premieresMesures(zone);
        return ResponseEntity.status(HttpStatus.CREATED).body(zone);
    }

    @Operation(summary = "Ajouter un endroit à mes zones", description = "Dix zones personnelles au maximum")
    @ApiResponse(responseCode = "201", description = "Zone ajoutée, visible seulement par son propriétaire")
    @PostMapping("/mes-zones")
    public ResponseEntity<AirZoneDTO> ajouterAMesZones(@Valid @RequestBody MaZoneDTO dto) {
        AirZoneDTO zone = airZoneService.ajouterAMesZones(dto);
        premieresMesures(zone);
        return ResponseEntity.status(HttpStatus.CREATED).body(zone);
    }

    @Operation(summary = "Retirer une de mes zones")
    @DeleteMapping("/mes-zones/{id}")
    public ResponseEntity<Void> retirerDeMesZones(@PathVariable Long id) {
        airZoneService.retirerDeMesZones(id);
        return ResponseEntity.noContent().build();
    }

    /** La zone a des mesures tout de suite ; si Open-Meteo ne répond pas, la mise à jour horaire s'en chargera. */
    private void premieresMesures(AirZoneDTO zone) {
        try {
            airReadingService.importerOpenMeteo(zone.getId());
        } catch (FeignException e) {
            log.warn("Premieres mesures indisponibles pour la zone {} : {}", zone.getId(), e.getMessage());
        }
    }

    @Operation(summary = "Modifier une zone")
    @ApiResponse(responseCode = "200", description = "Zone modifiée")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public ResponseEntity<AirZoneDTO> update(
            @Parameter(description = ID_DESC) @PathVariable Long id,
            @Valid @RequestBody AirZoneDTO dto) {
        return ResponseEntity.ok(airZoneService.update(id, dto));
    }

    @Operation(summary = "Supprimer une zone",
            description = "Supprime aussi ses sources de pollution et ses relevés")
    @ApiResponse(responseCode = "204", description = "Zone supprimée")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        airZoneService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ===================== Communication synchrone (OpenFeign) =====================

    @Operation(summary = "Vent prévu dans une zone", description = "Appelle le microservice Prévisions")
    @ApiResponse(responseCode = "200", description = "Zone et prévision de vent de la ville la plus proche")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @ApiResponse(responseCode = "503", description = "Microservice Prévisions indisponible")
    @GetMapping("/{id}/vent")
    public ResponseEntity<ZoneVentDTO> findVent(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(airZoneService.findVent(id));
    }

    // ===================== Query Methods =====================

    @Operation(summary = "Zones d'un type donné")
    @ApiResponse(responseCode = "200", description = "Liste des zones")
    @GetMapping("/type")
    public ResponseEntity<List<AirZoneDTO>> findByType(@RequestParam TypeZone type) {
        return ResponseEntity.ok(airZoneService.findByType(type));
    }

    @Operation(summary = "Rechercher des zones par nom")
    @ApiResponse(responseCode = "200", description = "Zones dont le nom contient le texte")
    @GetMapping("/nom")
    public ResponseEntity<List<AirZoneDTO>> findByNom(@RequestParam String nom) {
        return ResponseEntity.ok(airZoneService.findByNomContaining(nom));
    }
}
