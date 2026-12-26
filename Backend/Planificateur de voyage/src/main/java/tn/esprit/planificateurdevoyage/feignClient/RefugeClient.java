package tn.esprit.planificateurdevoyage.feignClient;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import tn.esprit.planificateurdevoyage.web.dto.ShelterDto;

/**
 * Client OpenFeign synchrone vers le microservice Refuges & Entraide (Django, résolu via Eureka).
 * Permet de localiser les abris proches des étapes d'un voyage en cas d'alerte.
 */
@FeignClient(name = "REFUGES")
public interface RefugeClient {

    @GetMapping("/api/shelters")
    List<ShelterDto> findAllShelters();
}
