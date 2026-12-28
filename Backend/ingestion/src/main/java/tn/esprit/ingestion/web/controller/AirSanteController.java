package tn.esprit.ingestion.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.ingestion.client.AirSanteClient;
import tn.esprit.ingestion.web.dto.airsante.PollutantDTO;

import java.util.List;

@RestController
@RequestMapping("/airsante")
@RequiredArgsConstructor
@Tag(name = "Polluants suivis", description = "Lus chez Air & Santé avec OpenFeign")
public class AirSanteController {

    private final AirSanteClient airSanteClient;

    @Operation(summary = "Lister les polluants connus par Air & Santé")
    @GetMapping("/pollutants")
    public ResponseEntity<List<PollutantDTO>> getPollutants() {
        return ResponseEntity.ok(airSanteClient.getPollutants());
    }
}