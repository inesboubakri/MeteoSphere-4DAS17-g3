package tn.esprit.air_et_sante.web.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Une phrase : au moins deux mots, sans lettre répétée trois fois ni chevron. Même règle dans Angular (air.rules.ts). */
@Pattern(regexp = "^(?!.*(?![iI])(\\p{L})\\1{2})[^<>{}]*\\p{L}{2,}[^<>{}]*\\s[^<>{}]*\\p{L}{2,}[^<>{}]*$", flags = Pattern.Flag.DOTALL)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Phrase {
    String message() default "Écrivez une vraie phrase";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
