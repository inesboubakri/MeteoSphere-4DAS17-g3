
package tn.esprit.ingestion.web.dto;

import jakarta.validation.constraints.*;

public record ProviderRequestDTO(

        @NotBlank
        String nom,

        @NotBlank
        String urlBase,

        @NotNull
        @Pattern(regexp = "OPEN_METEO|OPEN_WEATHER", message = "OPEN_METEO ou OPEN_WEATHER")
        String typeApi,

        @NotNull
        @Min(value = 300, message = "300 secondes au minimum : Open-Meteo limite le nombre d'appels par jour")
        Integer frequenceSecondes,

        boolean actif

) {}
