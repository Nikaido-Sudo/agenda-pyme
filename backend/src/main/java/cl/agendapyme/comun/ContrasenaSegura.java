package cl.agendapyme.comun;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

/** Contraseña de 12 caracteres o más, con mayúscula, minúscula y símbolo. Acepta null. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ContrasenaSegura.Validador.class)
public @interface ContrasenaSegura {

    int LARGO_MINIMO = 12;

    /** BCrypt no admite más de 72 bytes. */
    int MAXIMO_BYTES = 72;

    String message() default "La contraseña debe tener entre 12 y 72 caracteres, con mayúscula, minúscula y símbolo";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<ContrasenaSegura, String> {

        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            if (valor == null) {
                return true;
            }
            return valor.codePointCount(0, valor.length()) >= LARGO_MINIMO
                    && valor.getBytes(StandardCharsets.UTF_8).length <= MAXIMO_BYTES
                    && valor.codePoints().anyMatch(Character::isUpperCase)
                    && valor.codePoints().anyMatch(Character::isLowerCase)
                    && valor.codePoints().anyMatch(Validador::esSimbolo);
        }

        private static boolean esSimbolo(int c) {
            return !Character.isLetterOrDigit(c) && !Character.isWhitespace(c) && !Character.isISOControl(c);
        }
    }
}
