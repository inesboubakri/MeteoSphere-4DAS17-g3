package tn.esprit.air_et_sante.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.air_et_sante.service.IAssistantService;
import tn.esprit.air_et_sante.web.dto.QuestionDTO;
import tn.esprit.air_et_sante.web.dto.ReponseAssistantDTO;

@Tag(name = "Assistant", description = "Questions sur la qualité de l'air")
@RestController
@RequestMapping("/air-assistant")
@RequiredArgsConstructor
public class AssistantController {

    private final IAssistantService assistantService;

    @Operation(summary = "Poser une question", description = "Réponse rédigée par Gemini à partir des mesures enregistrées")
    @PostMapping
    public ResponseEntity<ReponseAssistantDTO> repondre(@Valid @RequestBody QuestionDTO question) {
        return ResponseEntity.ok(assistantService.repondre(question));
    }
}
