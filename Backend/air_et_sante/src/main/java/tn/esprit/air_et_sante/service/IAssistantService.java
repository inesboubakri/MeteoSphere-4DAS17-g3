package tn.esprit.air_et_sante.service;

import tn.esprit.air_et_sante.web.dto.QuestionDTO;
import tn.esprit.air_et_sante.web.dto.ReponseAssistantDTO;

public interface IAssistantService {
    ReponseAssistantDTO repondre(QuestionDTO question);
}
