package tn.esprit.air_et_sante.service;

import tn.esprit.air_et_sante.web.dto.VerificationZoneDTO;
import tn.esprit.air_et_sante.web.dto.LieuDTO;
import java.util.List;
import tn.esprit.air_et_sante.web.dto.PointDTO;
import tn.esprit.air_et_sante.web.dto.SourceProcheDTO;

public interface ILieuService {
    PointDTO decrire(double latitude, double longitude);

    /** Vrais lieux qui portent ce nom, ou une liste vide. */
    List<LieuDTO> chercher(String nom);

    /**
     * Compare le nom et la position avec les cartes : « ssss » ou un point en mer sont refusés.
     * Si les services de cartes ne répondent pas, aucune erreur et aucun lieu.
     */
    VerificationZoneDTO reconnaitre(String nom, double latitude, double longitude);

    /** Au plus dix sources possibles dans un rayon de 10 km, les plus importantes d'abord. */
    List<SourceProcheDTO> sourcesProches(double latitude, double longitude, boolean avecMasquees);

    void masquer(String osmId);

    void afficher(String osmId);
}
