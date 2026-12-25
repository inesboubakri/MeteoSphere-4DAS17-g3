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
import tn.esprit.prevision.domain.City;
import tn.esprit.prevision.service.ICityService;

/**
 * D. Partie 4 — Documentation et Test des Services REST
 * Contrôleur REST pour la gestion des villes.
 */
@Tag(name = "Villes", description = "Référentiel géographique des villes couvertes par les prévisions")
@RestController
@RequestMapping("/cities")
@RequiredArgsConstructor
public class CityController {

    private static final String ID_DESC   = "Identifiant unique de la ville (Long)";
    private static final String NOT_FOUND = "Ville introuvable";
    private static final String INVALID   = "Données invalides — le nom de la ville est obligatoire";
    private static final String MEDIA     = MediaType.APPLICATION_JSON_VALUE;

    private final ICityService cityService;

    @Operation(summary = "Lister toutes les villes",
               description = "Retourne la liste de toutes les villes enregistrées.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Liste retournée",
            content = @Content(mediaType = MEDIA, schema = @Schema(implementation = City.class))))
    @GetMapping
    public List<City> findAll() {
        return cityService.findAll();
    }

    @Operation(summary = "Consulter une ville", description = "Retourne le détail d'une ville par son ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ville trouvée",
                    content = @Content(mediaType = MEDIA, schema = @Schema(implementation = City.class))),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @GetMapping("/{id}")
    public City findById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        return cityService.findById(id);
    }

    @Operation(summary = "Créer une ville",
               description = "Enregistre une nouvelle ville. Le champ `nom` est obligatoire.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ville créée",
                    content = @Content(mediaType = MEDIA, schema = @Schema(implementation = City.class),
                            examples = @ExampleObject(value = """
                                    {"idCity":1,"nom":"Tunis","pays":"TN",\
                                    "latitude":36.8,"longitude":10.18,"zoneId":"TUN"}"""))),
            @ApiResponse(responseCode = "400", description = INVALID)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public City create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Corps de la ville à créer (sans idCity)",
                    required = true,
                    content = @Content(mediaType = MEDIA,
                            examples = @ExampleObject(value = """
                                    {"nom":"Sfax","pays":"TN","latitude":34.74,"longitude":10.76,"zoneId":"SFX"}""")))
            @RequestBody City city) {
        return cityService.create(city);
    }

    @Operation(summary = "Modifier une ville", description = "Met à jour intégralement une ville existante.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ville modifiée"),
            @ApiResponse(responseCode = "400", description = INVALID),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @PutMapping("/{id}")
    public City update(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id,
            @RequestBody City city) {
        return cityService.update(id, city);
    }

    @Operation(summary = "Supprimer une ville", description = "Supprime la ville, ses prévisions, ses précisions et sa correction.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Ville supprimée"),
            @ApiResponse(responseCode = "404", description = NOT_FOUND)
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(
            @Parameter(description = ID_DESC, example = "1", required = true)
            @PathVariable Long id) {
        cityService.deleteById(id);
    }
}

