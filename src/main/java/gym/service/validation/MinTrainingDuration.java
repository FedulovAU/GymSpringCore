package gym.service.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MinTrainingDurationValidator.class)
public @interface MinTrainingDuration {
    String message() default "Training duration is too short.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
