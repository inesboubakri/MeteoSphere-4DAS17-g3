package tn.esprit.air_et_sante.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.SituationSante;
import tn.esprit.air_et_sante.domain.enums.StatutConseil;

/** Conseil lu dans une API de santé publique, pour un profil ou une situation. */
@Entity
@Table(name = "conseil_externe")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConseilExterne {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idConseil;

    @Enumerated(EnumType.STRING)
    private ProfilSante profil;

    @Enumerated(EnumType.STRING)
    private SituationSante situation;

    // Phrase anglaise d'origine : sert aussi à ne pas importer deux fois le même conseil
    @Column(length = 500)
    private String texteOriginal;

    @Column(length = 500)
    private String texte;

    private String source;
    private String url;

    @Enumerated(EnumType.STRING)
    private StatutConseil statut;

    private LocalDateTime dateImport;
}
