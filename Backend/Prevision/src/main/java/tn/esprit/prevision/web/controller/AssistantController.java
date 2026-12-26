package tn.esprit.prevision.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.prevision.service.IAssistantService;
import tn.esprit.prevision.web.dto.QuestionDTO;
import tn.esprit.prevision.web.dto.ReponseAssistantDTO;

@Tag(name = "Assistant météo", description = "Questions sur la météo, par exemple « fera-t-il beau demain à Sfax ? »")
@RestController
@RequestMapping("/weather-assistant")
@RequiredArgsConstructor
public class AssistantController {

    private final IAssistantService assistantService;

    @Operation(summary = "Poser une question", description = "Réponse tirée des prévisions enregistrées, rédigée par Gemini si une clé est configurée")
    @PostMapping
    public ReponseAssistantDTO repondre(@Valid @RequestBody QuestionDTO question, Principal utilisateur) {
        return assistantService.repondre(question, utilisateur.getName());
    }
}
