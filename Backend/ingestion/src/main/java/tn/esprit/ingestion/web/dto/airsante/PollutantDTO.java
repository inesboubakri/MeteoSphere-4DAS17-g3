package tn.esprit.ingestion.web.dto.airsante;

import lombok.Data;

@Data
public class PollutantDTO {

    private Long id;
    private String nom;
    private String symbole;
    private String unite;
    private String effetsSante;
    private Double seuilAlerte;
}