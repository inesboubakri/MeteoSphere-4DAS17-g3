package tn.esprit.air_et_sante.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Lieu d'OpenStreetMap que l'administrateur ne veut plus proposer comme source de pollution. */
@Entity
@Table(name = "sources_masquees")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SourceMasquee {
    @Id
    private String osmId;
}
