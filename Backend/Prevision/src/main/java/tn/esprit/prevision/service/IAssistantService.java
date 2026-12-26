package tn.esprit.prevision.service;

import tn.esprit.prevision.web.dto.QuestionDTO;
import tn.esprit.prevision.web.dto.ReponseAssistantDTO;

public interface IAssistantService {
    ReponseAssistantDTO repondre(QuestionDTO question, String utilisateur);
}
