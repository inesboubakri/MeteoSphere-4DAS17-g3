package tn.esprit.air_et_sante.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Pattern;
import tn.esprit.air_et_sante.web.validator.NomValide;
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
    @Size(min = 3, max = 100, message = "Entre 3 et 100 caractères")
    @NomValide
    private String nom;

    @NotBlank(message = "Le symbole est obligatoire")
    @Pattern(regexp = "^[A-Za-z][A-Za-z0-9.,-]{0,14}$", message = "Une lettre, puis lettres, chiffres, point ou tiret : PM2.5, O3…")
    private String symbole;

    @NotBlank(message = "L'unité est obligatoire")
    @Pattern(regexp = "^([µμ]g/m[3³]|mg/m[3³]|ppm|ppb)$", message = "Unité acceptée : µg/m3, mg/m3, ppm ou ppb")
    private String unite;

    @Size(max = 255, message = "255 caractères au maximum")
    private String effetsSante;

    @NotNull(message = "Le seuil d'alerte est obligatoire")
    @Positive(message = "Le seuil d'alerte doit être strictement positif")
    @DecimalMax(value = "100000", message = "100 000 au maximum")
    private Double seuilAlerte;
}
