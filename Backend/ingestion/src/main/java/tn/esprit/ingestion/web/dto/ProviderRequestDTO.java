
package tn.esprit.ingestion.web.dto;

import jakarta.validation.constraints.*;

public record ProviderRequestDTO(

        @NotBlank
        String nom,

        @NotBlank
        String urlBase,

        @NotBlank
        String typeApi,

        @NotNull
        @Min(1)
        Integer frequenceSecondes,

        boolean actif

) {}
