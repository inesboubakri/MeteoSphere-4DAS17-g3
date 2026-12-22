package tn.esprit.air_et_sante.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PollutantDTO {

    private Long id;
    @NotBlank(message = "Le nom du polluant est obligatoire")
    @Size(max = 255, message = "255 caractères au maximum")
    private String nom;

    @NotBlank(message = "Le symbole est obligatoire")
    @Size(max = 255, message = "255 caractères au maximum")
    private String symbole;

    @NotBlank(message = "L'unité est obligatoire")
    @Size(max = 255, message = "255 caractères au maximum")
    private String unite;

    @Size(max = 255, message = "255 caractères au maximum")
    private String effetsSante;

    @NotNull(message = "Le seuil d'alerte est obligatoire")
    @Positive(message = "Le seuil d'alerte doit être strictement positif")
    private Double seuilAlerte;
}
