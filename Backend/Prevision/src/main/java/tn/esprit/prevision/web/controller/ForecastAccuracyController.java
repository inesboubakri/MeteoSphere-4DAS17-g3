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
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import tn.esprit.prevision.domain.ForecastAccuracy;
import tn.esprit.prevision.service.IForecastAccuracyService;

/**
 * D. Partie 4 — Documentation et Test des Services REST
 * Contrôleur REST pour les métriques de précision des modèles (MAE / RMSE).
 */
@Tag(name = "Précision des modèles",
     description = "Métriques d'évaluation des modèles : MAE (Mean Absolute Error) et RMSE (Root Mean Square Error)")
@RestController
@RequestMapping("/forecast-accuracies")
@RequiredArgsConstructor
public class ForecastAccuracyController {

    private static final String ID_DESC   = "Identifiant unique de la mesure de précision (Long)";
    private static final String NOT_FOUND = "Mesure de précision introuvable";
    private static final String INVALID   = "Données invalides";
    private static final String MEDIA     = MediaType.APPLICATION_JSON_VALUE;

    private final IForecastAccuracyService accuracyService;

    @Operation(summary = "Lister les mesures de précision",
               description = "Retourne toutes les évaluations MAE/RMSE enregistrées pour les modèles.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Liste retournée",
            content = @Content(mediaType = MEDIA,
                    schema = @Schema(implementation = ForecastAccuracy.class))))
    @GetMapping
    public List<ForecastAccuracy> findAll() {
        return accuracyService.findAll();
    }

    @Operation(summary = "Consulter une mesure de précision")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mesure trouvée",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = ForecastAccuracy.class))),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @GetMapping("/{id}")
    public ForecastAccuracy findById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        return accuracyService.findById(id);
    }

    @Operation(summary = "Créer une mesure de précision",
               description = "Enregistre une évaluation MAE/RMSE pour un modèle donné.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mesure créée",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = ForecastAccuracy.class))),
            @ApiResponse(responseCode = "400", description = INVALID)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ForecastAccuracy create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(mediaType = MEDIA,
                            examples = @ExampleObject(value = """
                                    {
                                      "dateEvaluation": "2026-11-29T00:00:00",
                                      "mae": 1.23,
                                      "rmse": 1.87,
                                      "forecastModel": {"idModel": 1}
                                    }""")))
            @RequestBody ForecastAccuracy accuracy) {
        return accuracyService.create(accuracy);
    }

    @Operation(summary = "Modifier une mesure de précision")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mesure modifiée"),
            @ApiResponse(responseCode = "400", description = INVALID),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @PutMapping("/{id}")
    public ForecastAccuracy update(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id,
            @RequestBody ForecastAccuracy accuracy) {
        return accuracyService.update(id, accuracy);
    }

    @Operation(summary = "Supprimer une mesure de précision")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mesure supprimée"),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        accuracyService.deleteById(id);
    }
}

