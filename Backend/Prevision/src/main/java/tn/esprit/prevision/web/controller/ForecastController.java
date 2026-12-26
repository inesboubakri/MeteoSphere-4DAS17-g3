package tn.esprit.prevision.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import tn.esprit.prevision.domain.Forecast;
import tn.esprit.prevision.service.IConsensusService;
import tn.esprit.prevision.service.IForecastImportService;
import tn.esprit.prevision.service.IForecastService;
import tn.esprit.prevision.web.dto.ConsensusDTO;

/**
 * D. Partie 4 — Documentation et Test des Services REST
 * Contrôleur REST pour les prévisions météorologiques.
 *
 * <p>Toutes les routes sont préfixées par {@code /api} (context-path) :
 * <ul>
 *   <li>GET    /api/forecasts         — liste complète</li>
 *   <li>GET    /api/forecasts/{id}    — détail</li>
 *   <li>POST   /api/forecasts         — création</li>
 *   <li>PUT    /api/forecasts/{id}    — mise à jour</li>
 *   <li>DELETE /api/forecasts/{id}    — suppression</li>
 * </ul>
 */
@Tag(name = "Prévisions", description = "Gestion des prévisions météorologiques")
@RestController
@RequestMapping("/forecasts")
@RequiredArgsConstructor
public class ForecastController {

    private static final String ID_DESC   = "Identifiant unique de la prévision (Long)";
    private static final String NOT_FOUND = "Prévision introuvable";
    private static final String INVALID   = "Données invalides — champ requis manquant ou format incorrect";
    private static final String MEDIA     = MediaType.APPLICATION_JSON_VALUE;

    private final IForecastService forecastService;
    private final IForecastImportService importService;
    private final IConsensusService consensusService;

    // ------------------------------------------------------------------ IMPORT
    @Operation(
            summary     = "Importer les prévisions d'Open-Meteo",
            description = "24 heures et 7 jours pour la ville donnée, ou pour toutes les villes sans cityId. "
                    + "Lancé aussi automatiquement toutes les heures.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Import terminé"),
            @ApiResponse(responseCode = "404", description = "Ville introuvable"),
            @ApiResponse(responseCode = "503", description = "Open-Meteo injoignable")
    })
    @PostMapping("/import")
    public Map<String, Integer> importer(@RequestParam(required = false) Long cityId) {
        return Map.of("previsions", cityId == null ? importService.importerTout() : importService.importerVille(cityId));
    }

    // ------------------------------------------------------------------ GET ALL
    @Operation(
            summary     = "Lister toutes les prévisions",
            description = "Retourne la liste complète des prévisions enregistrées en base.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste retournée avec succès",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = Forecast.class)))
    })
    @GetMapping
    public List<Forecast> findAll() {
        return forecastService.findAll();
    }

    // ------------------------------------------------------------------ GET ONE
    @Operation(
            summary     = "Consulter une prévision",
            description = "Retourne le détail d'une prévision identifiée par son ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Prévision trouvée",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = Forecast.class))),
            @ApiResponse(responseCode = "404", description = NOT_FOUND,
                    content = @Content(mediaType = MEDIA,
                            examples = @ExampleObject(value = """
                                    {"statut":404,"message":"Prévision [42] introuvable",\
                                    "horodatage":"2026-11-29T21:00:00"}""")))
    })
    @GetMapping("/{id}")
    public Forecast findById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        return forecastService.findById(id);
    }

    // ------------------------------------------------------------------ CONSENSUS
    @Operation(
            summary     = "Détail du consensus",
            description = "Température donnée par chaque modèle (ECMWF, GFS, ICON), poids de chacun et écart entre eux.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste vide si la prévision ne vient pas du consensus"),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @GetMapping("/{id}/consensus")
    public ConsensusDTO consensus(@Parameter(description = ID_DESC, example = "1") @PathVariable Long id) {
        return consensusService.consulter(id);
    }

    // ------------------------------------------------------------------ POST
    @Operation(
            summary     = "Créer une prévision",
            description = "Enregistre une nouvelle prévision. Les champs `temperature`, `dateCible` et `typePrevision` sont obligatoires.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Prévision créée avec succès",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = Forecast.class))),
            @ApiResponse(responseCode = "400", description = INVALID,
                    content = @Content(mediaType = MEDIA,
                            examples = @ExampleObject(value = """
                                    {"statut":400,"message":"La température est obligatoire",\
                                    "horodatage":"2026-11-29T21:00:00"}""")))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Forecast create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Corps de la prévision à créer (sans idForecast)",
                    required = true,
                    content = @Content(mediaType = MEDIA,
                            examples = @ExampleObject(value = """
                                    {
                                      "dateEmission": "2026-12-25T06:00:00",
                                      "dateCible": "2026-12-25T12:00:00",
                                      "typePrevision": "HORAIRE",
                                      "temperature": 22.5,
                                      "humidite": 65.0,
                                      "vitesseVent": 15.0,
                                      "pression": 1015.0,
                                      "precipitation": 0.0,
                                      "city": {"idCity": 1},
                                      "weatherCondition": {"idCondition": 1},
                                      "forecastModel": {"idModel": 1}
                                    }""")))
            @RequestBody Forecast forecast) {
        return forecastService.create(forecast);
    }

    // ------------------------------------------------------------------ PUT
    @Operation(
            summary     = "Modifier une prévision",
            description = "Met à jour intégralement une prévision existante.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Prévision modifiée",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = Forecast.class))),
            @ApiResponse(responseCode = "400", description = INVALID),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @PutMapping("/{id}")
    public Forecast update(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id,
            @RequestBody Forecast forecast) {
        return forecastService.update(id, forecast);
    }

    // ------------------------------------------------------------------ DELETE
    @Operation(
            summary     = "Supprimer une prévision",
            description = "Supprime définitivement la prévision identifiée par son ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Prévision supprimée (aucun contenu)"),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        forecastService.deleteById(id);
    }
}

