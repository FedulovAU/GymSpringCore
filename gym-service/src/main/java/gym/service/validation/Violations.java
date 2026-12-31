package gym.service.validation;

import jakarta.validation.ConstraintValidatorContext;

final class Violations {

    private Violations() {
    }

    static boolean reject(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        return false;
    }
}
