package tn.esprit.air_et_sante;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import tn.esprit.air_et_sante.domain.enums.*;
import tn.esprit.air_et_sante.web.dto.*;
import tn.esprit.air_et_sante.web.validator.AirReadingRequestValidator;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Tests de validation (Bean Validation + validateur personnalisé), sans base de données. */
class ValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;
    private final AirReadingRequestValidator airReadingValidator = new AirReadingRequestValidator();

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    @Test
    void dtoVides_champsObligatoiresRejetes() {
        assertEquals(Set.of("nom", "latitude", "longitude", "type"), champsInvalides(new AirZoneDTO()));
        assertEquals(Set.of("nom", "symbole", "unite", "seuilAlerte"), champsInvalides(new PollutantDTO()));
        assertEquals(Set.of("nom", "type", "latitude", "longitude", "typeEmission", "zoneId"),
                champsInvalides(new PollutionSourceDTO()));
        assertEquals(Set.of("zoneId", "pollutantId", "concentration", "dateMesure", "source"),
                champsInvalides(new AirReadingRequestDTO()));
        assertEquals(Set.of("niveau", "message"), champsInvalides(new HealthAdviceDTO()));
        assertEquals(Set.of("userId", "profil", "age"), champsInvalides(new SensitivityCacheDTO()));
        assertEquals(Set.of("intervalle", "unite", "active"), champsInvalides(new TachePlanifieeDTO()));
        assertEquals(Set.of("texte", "statut"), champsInvalides(new ConseilExterneDTO()));
    }

    @Test
    void coordonneesHorsLimites_rejetees() {
        AirZoneDTO dto = AirZoneDTO.builder().nom("Zone").latitude(90.1).longitude(-180.1)
                .type(TypeZone.COTIER).build();
        assertEquals(Set.of("latitude", "longitude"), champsInvalides(dto));

        dto.setLatitude(90.0);
        dto.setLongitude(-180.0);
        assertTrue(champsInvalides(dto).isEmpty());
    }

    @Test
    void seuilNulOuNegatif_etTexteTropLong_rejetes() {
        for (double seuil : new double[]{0, -5}) {
            PollutantDTO dto = PollutantDTO.builder().nom("Ozone").symbole("O3").unite("µg/m³")
                    .effetsSante("x".repeat(256)).seuilAlerte(seuil).build();
            assertEquals(Set.of("seuilAlerte", "effetsSante"), champsInvalides(dto));
        }
    }

    @Test
    void releve_dateFuture_validateurPersonnaliseRejette() {
        Errors futur = valider(LocalDateTime.now().plusHours(1));
        Errors passe = valider(LocalDateTime.now().minusHours(1));

        assertTrue(futur.hasFieldErrors("dateMesure"));
        assertFalse(passe.hasErrors());
    }

    @Test
    void releve_tropAncien_rejete() {
        assertTrue(valider(LocalDateTime.now().minusYears(2)).hasFieldErrors("dateMesure"));
    }

    @Test
    void noms_texteAuHasardRejete() {
        for (String nom : new String[]{"ssss", "ab", "123", "@@@@", "Zone <b>", "  "}) {
            assertEquals(Set.of("nom"), champsInvalides(zoneNommee(nom)), nom);
        }
        for (String nom : new String[]{"Gabès zone industrielle", "Cité El Khadra", "Phase III", "L'Ariana", "تونس", "Route RN1"}) {
            assertTrue(champsInvalides(zoneNommee(nom)).isEmpty(), nom);
        }
    }

    private static AirZoneDTO zoneNommee(String nom) {
        return AirZoneDTO.builder().nom(nom).latitude(33.9).longitude(10.1).type(TypeZone.COTIER).build();
    }

    @Test
    void polluantEtConseil_formatsControles() {
        assertEquals(Set.of("symbole", "unite"), champsInvalides(PollutantDTO.builder().nom("Ozone").symbole("0 3")
                .unite("litres").seuilAlerte(10.0).build()));
        HealthAdviceDTO conseil = HealthAdviceDTO.builder().niveau(IndiceQualiteAir.BON).message("aaaaaaaaaaaa").ageMin(-1).build();
        assertEquals(Set.of("message", "ageMin"), champsInvalides(conseil));
        conseil.setMessage("Aérez votre logement ce matin.");
        conseil.setAgeMin(null);
        assertTrue(champsInvalides(conseil).isEmpty());
    }

    private Errors valider(LocalDateTime dateMesure) {
        AirReadingRequestDTO dto = AirReadingRequestDTO.builder().dateMesure(dateMesure).build();
        Errors errors = new BeanPropertyBindingResult(dto, "airReadingRequestDTO");
        airReadingValidator.validate(dto, errors);
        return errors;
    }

    private static <T> Set<String> champsInvalides(T dto) {
        return validator.validate(dto).stream()
                .map((ConstraintViolation<T> v) -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
