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
import tn.esprit.prevision.domain.ForecastModel;
import tn.esprit.prevision.service.IForecastModelService;

/**
 * D. Partie 4 — Documentation et Test des Services REST
 * Contrôleur REST pour les modèles de prévision météo.
 */
@Tag(name = "Modèles de prévision", description = "Moteurs météo utilisés pour générer les prévisions")
@RestController
@RequestMapping("/forecast-models")
@RequiredArgsConstructor
public class ForecastModelController {

    private static final String ID_DESC   = "Identifiant unique du modèle (Long)";
    private static final String NOT_FOUND = "Modèle de prévision introuvable";
    private static final String INVALID   = "Données invalides";
    private static final String MEDIA     = MediaType.APPLICATION_JSON_VALUE;

    private final IForecastModelService modelService;

    @Operation(summary = "Lister les modèles de prévision",
               description = "Retourne tous les modèles météo enregistrés.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Liste retournée",
            content = @Content(mediaType = MEDIA,
                    schema = @Schema(implementation = ForecastModel.class))))
    @GetMapping
    public List<ForecastModel> findAll() {
        return modelService.findAll();
    }

    @Operation(summary = "Consulter un modèle de prévision")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Modèle trouvé",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = ForecastModel.class))),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @GetMapping("/{id}")
    public ForecastModel findById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        return modelService.findById(id);
    }

    @Operation(summary = "Créer un modèle de prévision",
               description = "Enregistre un nouveau moteur météo.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Modèle créé",
                    content = @Content(mediaType = MEDIA,
                            schema = @Schema(implementation = ForecastModel.class))),
            @ApiResponse(responseCode = "400", description = INVALID)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ForecastModel create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(mediaType = MEDIA,
                            examples = @ExampleObject(value = """
                                    {"nom":"GFS","version":"v16","description":"Modèle global de la NOAA"}""")))
            @RequestBody ForecastModel model) {
        return modelService.create(model);
    }

    @Operation(summary = "Modifier un modèle de prévision")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Modèle modifié"),
            @ApiResponse(responseCode = "400", description = INVALID),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @PutMapping("/{id}")
    public ForecastModel update(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id,
            @RequestBody ForecastModel model) {
        return modelService.update(id, model);
    }

    @Operation(summary = "Supprimer un modèle, ses prévisions et ses précisions")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Modèle supprimé"),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        modelService.deleteById(id);
    }
}

