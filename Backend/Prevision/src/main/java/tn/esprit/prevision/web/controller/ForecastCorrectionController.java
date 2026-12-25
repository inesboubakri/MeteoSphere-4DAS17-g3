package tn.esprit.prevision.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.prevision.domain.ForecastCorrection;
import tn.esprit.prevision.service.IForecastCorrectionService;

/** Pas de POST : les corrections sont créées par les mesures reçues ou par le recalcul de précision. */
@Tag(name = "Corrections", description = "Écart local entre température mesurée et température prévue")
@RestController
@RequestMapping("/forecast-corrections")
@RequiredArgsConstructor
public class ForecastCorrectionController {

    private final IForecastCorrectionService correctionService;

    @Operation(summary = "Lister les corrections")
    @GetMapping
    public List<ForecastCorrection> findAll() {
        return correctionService.findAll();
    }

    @Operation(summary = "Consulter une correction")
    @GetMapping("/{id}")
    public ForecastCorrection findById(@PathVariable Long id) {
        return correctionService.findById(id);
    }

    @Operation(summary = "Ajuster une correction", description = "Seul ecartTemperature (-10 à 10 °C) est modifiable.")
    @PutMapping("/{id}")
    public ForecastCorrection update(@PathVariable Long id, @RequestBody ForecastCorrection correction) {
        return correctionService.update(id, correction);
    }

    @Operation(summary = "Supprimer une correction")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable Long id) {
        correctionService.deleteById(id);
    }
}
