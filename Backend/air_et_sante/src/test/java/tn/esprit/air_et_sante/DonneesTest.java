package tn.esprit.air_et_sante;

import tn.esprit.air_et_sante.domain.AirReading;
import tn.esprit.air_et_sante.domain.AirZone;
import tn.esprit.air_et_sante.domain.HealthAdvice;
import tn.esprit.air_et_sante.domain.Pollutant;
import tn.esprit.air_et_sante.domain.PollutionSource;
import tn.esprit.air_et_sante.domain.SensitivityCache;
import tn.esprit.air_et_sante.domain.enums.IndiceQualiteAir;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.SourceReleve;
import tn.esprit.air_et_sante.domain.enums.TypeSourcePollution;
import tn.esprit.air_et_sante.domain.enums.TypeZone;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Fabrique d'entités (non enregistrées) partagée par les tests. */
final class DonneesTest {

    static final Long ID_INEXISTANT = 999_999L;

    private DonneesTest() {
    }

    /** Fait comme si cet utilisateur était connecté avec Keycloak. */
    static void connecter(Long userId, String email, String... roles) {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "none").claim("compteId", userId).claim("email", email).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt,
                AuthorityUtils.createAuthorityList(roles)));
    }

    static AirZone zone(String nom, TypeZone type) {
        AirZone zone = new AirZone();
        zone.setNom(nom);
        zone.setLatitude(36.8);
        zone.setLongitude(10.18);
        zone.setType(type);
        return zone;
    }

    static Pollutant polluant(String symbole, double seuil) {
        Pollutant pollutant = new Pollutant();
        pollutant.setNom("Polluant " + symbole);
        pollutant.setSymbole(symbole);
        pollutant.setUnite("µg/m³");
        pollutant.setEffetsSante("Irritation");
        pollutant.setSeuilAlerte(seuil);
        return pollutant;
    }

    static PollutionSource source(AirZone zone, Pollutant... pollutants) {
        PollutionSource source = new PollutionSource();
        source.setNom("Usine test");
        source.setType(TypeSourcePollution.USINE);
        source.setLatitude(36.85);
        source.setLongitude(10.2);
        source.setTypeEmission("SO2");
        source.setAirZone(zone);
        source.getPollutants().addAll(List.of(pollutants));
        return source;
    }

    static AirReading releve(AirZone zone, Pollutant pollutant, double concentration,
                             LocalDateTime date, IndiceQualiteAir indice) {
        return AirReading.builder().airZone(zone).pollutant(pollutant).concentration(concentration)
                .dateMesure(date).source(SourceReleve.API).indice(indice).build();
    }

    static HealthAdvice conseil(Pollutant pollutant, IndiceQualiteAir niveau, ProfilSante profil, String message) {
        HealthAdvice advice = new HealthAdvice();
        advice.setPollutant(pollutant);
        advice.setNiveau(niveau);
        advice.setProfil(profil);
        advice.setMessage(message);
        return advice;
    }

    static SensitivityCache profil(Long userId, ProfilSante profil, Pollutant... pollutants) {
        SensitivityCache cache = new SensitivityCache();
        cache.setUserId(userId);
        cache.setProfil(profil);
        cache.getPollutants().addAll(List.of(pollutants));
        return cache;
    }
}
