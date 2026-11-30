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
import tn.esprit.prevision.domain.WeatherCondition;
import tn.esprit.prevision.service.IWeatherConditionService;

/**
 * D. Partie 4 — Documentation et Test des Services REST
 * Contrôleur REST pour les conditions météorologiques.
 */
@Tag(name = "Conditions météo", description = "Catalogue des conditions météorologiques (ensoleillé, nuageux…)")
@RestController
@RequestMapping("/weather-conditions")
@RequiredArgsConstructor
public class WeatherConditionController {

    private static final String ID_DESC   = "Identifiant unique de la condition (Long)";
    private static final String NOT_FOUND = "Condition météo introuvable";
    private static final String INVALID   = "Données invalides";
    private static final String MEDIA     = MediaType.APPLICATION_JSON_VALUE;

    private final IWeatherConditionService conditionService;

    @Operation(summary = "Lister les conditions météo",
               description = "Retourne le catalogue complet des conditions météorologiques.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Liste retournée",
            content = @Content(mediaType = MEDIA,
                    schema = @Schema(implementation = WeatherCondition.class))))
    @GetMapping
    public List<WeatherCondition> findAll() {
        return conditionService.findAll();
    }

    @Operation(summary = "Consulter une condition météo")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Condition trouvée",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = WeatherCondition.class))),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @GetMapping("/{id}")
    public WeatherCondition findById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        return conditionService.findById(id);
    }

    @Operation(summary = "Créer une condition météo",
               description = "Ajoute une nouvelle condition au catalogue.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Condition créée",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = WeatherCondition.class))),
            @ApiResponse(responseCode = "400", description = INVALID)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WeatherCondition create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(mediaType = MEDIA,
                            examples = @ExampleObject(value = """
                                    {"code":"SUNNY","libelle":"Ensoleillé",\
                                    "description":"Ciel dégagé, fort ensoleillement"}""")))
            @RequestBody WeatherCondition condition) {
        return conditionService.create(condition);
    }

    @Operation(summary = "Modifier une condition météo")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Condition modifiée"),
            @ApiResponse(responseCode = "400", description = INVALID),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @PutMapping("/{id}")
    public WeatherCondition update(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id,
            @RequestBody WeatherCondition condition) {
        return conditionService.update(id, condition);
    }

    @Operation(summary = "Supprimer une condition météo")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Condition supprimée"),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        conditionService.deleteById(id);
    }
}

