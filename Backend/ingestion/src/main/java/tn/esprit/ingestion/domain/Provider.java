
package tn.esprit.ingestion.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "providers")
public class Provider {

    @Id
    private String idProvider;

    private String nom;

    private String urlBase;

    private String typeApi;

    private Integer frequenceSecondes;

    private boolean actif;
}

