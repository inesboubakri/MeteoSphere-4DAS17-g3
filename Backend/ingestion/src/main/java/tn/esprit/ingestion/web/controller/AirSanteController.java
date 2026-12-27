package tn.esprit.ingestion.web.controller;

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
public class AirSanteController {

    private final AirSanteClient airSanteClient;

    @GetMapping("/pollutants")
    public ResponseEntity<List<PollutantDTO>> getPollutants() {
        return ResponseEntity.ok(airSanteClient.getPollutants());
    }
}