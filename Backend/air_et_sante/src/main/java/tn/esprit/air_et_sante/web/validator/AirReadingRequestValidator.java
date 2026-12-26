package tn.esprit.air_et_sante.web.validator;

import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import tn.esprit.air_et_sante.web.dto.AirReadingRequestDTO;

@Component
public class AirReadingRequestValidator implements Validator {

    @Override
    public boolean supports(Class<?> classe) {
        return AirReadingRequestDTO.class.equals(classe);
    }

    @Override
    public void validate(Object target, Errors errors) {
        AirReadingRequestDTO dto = (AirReadingRequestDTO) target;

        if (dto.getDateMesure() == null) {
            return; // Les champs obligatoires sont traités par Bean Validation.
        }

        if (dto.getDateMesure().isAfter(LocalDateTime.now(ZoneId.systemDefault()))) {
            errors.rejectValue("dateMesure",
                    "airReading.dateMesure.future",
                    "La date de mesure ne peut pas être dans le futur");
        }
        if (dto.getDateMesure().isBefore(LocalDateTime.now(ZoneId.systemDefault()).minusYears(1))) {
            errors.rejectValue("dateMesure", "airReading.dateMesure.ancienne", "La mesure date de plus d'un an");
        }
    }
}
