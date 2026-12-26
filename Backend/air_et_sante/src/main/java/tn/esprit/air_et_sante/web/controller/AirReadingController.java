package tn.esprit.air_et_sante.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.service.IAirReadingService;
import tn.esprit.air_et_sante.web.dto.AirReadingRequestDTO;
import tn.esprit.air_et_sante.web.dto.AirReadingResponseDTO;
import tn.esprit.air_et_sante.web.dto.PollutionMoyenneZoneDTO;
import tn.esprit.air_et_sante.web.dto.SyntheseZoneDTO;
import tn.esprit.air_et_sante.web.dto.TopZonePollueeDTO;
import tn.esprit.air_et_sante.web.dto.ZoneQualiteDTO;
import tn.esprit.air_et_sante.web.validator.AirReadingRequestValidator;

@Tag(name = "Relevés", description = "Gestion des relevés de qualité de l'air")
@RestController
@RequestMapping("/air-readings")
@RequiredArgsConstructor
public class AirReadingController {

    private static final String ID_DESC = "Identifiant du relevé";
    private static final String NOT_FOUND = "Relevé introuvable";
    private static final String INVALID = "Données invalides";

    private final IAirReadingService airReadingService;
    private final AirReadingRequestValidator airReadingRequestValidator;

    @Operation(summary = "Lister les relevés")
    @ApiResponse(responseCode = "200", description = "Liste des relevés")
    @GetMapping
    public ResponseEntity<List<AirReadingResponseDTO>> findAll() {
        return ResponseEntity.ok(airReadingService.findAll());
    }

    @Operation(summary = "Consulter un relevé")
    @ApiResponse(responseCode = "200", description = "Relevé trouvé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @GetMapping("/{id}")
    public ResponseEntity<AirReadingResponseDTO> findById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        return ResponseEntity.ok(airReadingService.findById(id));
    }

    @Operation(summary = "Créer un relevé", description = "L'indice est calculé à partir du seuil d'alerte s'il est absent")
    @ApiResponse(responseCode = "201", description = "Relevé créé")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = "Zone ou polluant introuvable")
    @PreAuthorize("hasRole('admin')")
    @PostMapping
    public ResponseEntity<?> creer(
            @Valid @RequestBody AirReadingRequestDTO dto,
            BindingResult result) {

        airReadingRequestValidator.validate(dto, result);

        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(erreursParChamp(result));
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(airReadingService.creer(dto));
    }

    @Operation(summary = "Modifier un relevé", description = "L'indice est recalculé s'il est absent")
    @ApiResponse(responseCode = "200", description = "Relevé modifié")
    @ApiResponse(responseCode = "400", description = INVALID)
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @Parameter(description = ID_DESC) @PathVariable Long id,
            @Valid @RequestBody AirReadingRequestDTO dto,
            BindingResult result) {

        airReadingRequestValidator.validate(dto, result);

        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(erreursParChamp(result));
        }

        return ResponseEntity.ok(airReadingService.update(id, dto));
    }

    @Operation(summary = "Supprimer un relevé")
    @ApiResponse(responseCode = "204", description = "Relevé supprimé")
    @ApiResponse(responseCode = "404", description = NOT_FOUND)
    @PreAuthorize("hasRole('admin')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@Parameter(description = ID_DESC) @PathVariable Long id) {
        airReadingService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Importer les relevés actuels d'une zone", description = "Appelle l'API externe Open-Meteo")
    @ApiResponse(responseCode = "201", description = "Relevés créés")
    @ApiResponse(responseCode = "404", description = "Zone introuvable")
    @ApiResponse(responseCode = "503", description = "Open-Meteo indisponible")
    @PreAuthorize("hasRole('admin')")
    @PostMapping("/import/{zoneId}")
    public ResponseEntity<List<AirReadingResponseDTO>> importerOpenMeteo(
            @Parameter(description = "Identifiant de la zone") @PathVariable Long zoneId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(airReadingService.importerOpenMeteo(zoneId));
    }

    /** Même format que GlobalExceptionHandler : un message par champ invalide. */
    private Map<String, String> erreursParChamp(BindingResult result) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        result.getFieldErrors().forEach(err ->
                erreurs.putIfAbsent(err.getField(), err.getDefaultMessage()));
        return erreurs;
    }

    // ===================== Query Methods =====================

    @Operation(summary = "Relevés d'une zone, du plus récent au plus ancien")
    @ApiResponse(responseCode = "200", description = "Liste des relevés de la zone")
    @GetMapping("/zone/{zoneId}")
    public ResponseEntity<List<AirReadingResponseDTO>> findByZone(
            @Parameter(description = "Identifiant de la zone") @PathVariable Long zoneId) {
        return ResponseEntity.ok(airReadingService.findByZone(zoneId));
    }

    @Operation(summary = "Relevés d'un indice donné (paginé)")
    @ApiResponse(responseCode = "200", description = "Page de relevés")
    @GetMapping("/indice")
    public ResponseEntity<Page<AirReadingResponseDTO>> findByIndice(
            @RequestParam IndiceQualiteAir indice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {
        return ResponseEntity.ok(airReadingService.findByIndice(indice, PageRequest.of(page, size)));
    }

    // ===================== JPQL =====================

    @Operation(summary = "Relevés d'une zone et d'un polluant sur une période")
    @ApiResponse(responseCode = "200", description = "Liste des relevés")
    @GetMapping("/recherche")
    public ResponseEntity<List<AirReadingResponseDTO>> rechercherReleves(
            @RequestParam Long zoneId,
            @RequestParam Long pollutantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateDebut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFin) {
        return ResponseEntity.ok(airReadingService.rechercherReleves(
                zoneId, pollutantId, dateDebut, dateFin));
    }

    @Operation(summary = "Dernier relevé de chaque polluant dans une zone")
    @ApiResponse(responseCode = "200", description = "Qualité de l'air actuelle de la zone")
    @GetMapping("/zone/{zoneId}/derniers")
    public ResponseEntity<List<AirReadingResponseDTO>> derniersReleves(
            @Parameter(description = "Identifiant de la zone") @PathVariable Long zoneId) {
        return ResponseEntity.ok(airReadingService.derniersReleves(zoneId));
    }

    @Operation(summary = "Qualité actuelle de chaque zone", description = "Indice du pire polluant de la zone")
    @ApiResponse(responseCode = "200", description = "Une ligne par zone qui a des relevés")
    @GetMapping("/qualite-zones")
    public ResponseEntity<List<ZoneQualiteDTO>> qualiteParZone() {
        return ResponseEntity.ok(airReadingService.qualiteParZone());
    }

    @Operation(summary = "Concentration moyenne par zone et par polluant")
    @ApiResponse(responseCode = "200", description = "Liste des moyennes")
    @GetMapping("/moyenne-zones")
    public ResponseEntity<List<PollutionMoyenneZoneDTO>> pollutionMoyenneParZone() {
        return ResponseEntity.ok(airReadingService.pollutionMoyenneParZone());
    }

    @Operation(summary = "Synthèse par zone et par polluant", description = "Moyenne, maximum et indice sur 1 à 30 jours")
    @ApiResponse(responseCode = "200", description = "Synthèse de la période")
    @ApiResponse(responseCode = "400", description = INVALID)
    @GetMapping("/synthese")
    public ResponseEntity<List<SyntheseZoneDTO>> synthese(@RequestParam(defaultValue = "1") int jours) {
        return ResponseEntity.ok(airReadingService.synthese(jours));
    }

    @Operation(summary = "Top des zones par nombre de dépassements du seuil")
    @ApiResponse(responseCode = "200", description = "Zones classées par nombre de dépassements décroissant")
    @GetMapping("/top-zones")
    public ResponseEntity<List<TopZonePollueeDTO>> topZonesPolluees(@RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(airReadingService.topZonesPolluees(PageRequest.of(0, limit)));
    }
}
