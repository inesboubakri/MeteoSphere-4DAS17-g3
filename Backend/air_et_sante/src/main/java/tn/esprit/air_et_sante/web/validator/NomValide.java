package tn.esprit.air_et_sante.web.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Un vrai nom : au moins deux lettres, sans symbole bizarre ni lettre répétée trois fois (« ssss »).
 * Le i est permis pour les chiffres romains (« Phase III »). Même règle dans Angular (air.rules.ts).
 */
@Pattern(regexp = "^(?!.*(?![iI])(\\p{L})\\1{2})(?=.*\\p{L}.*\\p{L})[\\p{L}\\d][\\p{L}\\p{M}\\d '’\"«».,:°()/&+–—-]*$")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface NomValide {
    String message() default "Ce texte ne ressemble pas à un vrai nom";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
