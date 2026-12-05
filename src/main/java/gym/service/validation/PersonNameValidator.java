package gym.service.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PersonNameValidator implements ConstraintValidator<PersonName, String> {
    private static final String NAME_PATTERN = "\\p{L}+";

    private String field;
    private boolean required;

    @Override
    public void initialize(PersonName annotation) {
        field = annotation.field();
        required = annotation.required();
    }

    @Override
    public boolean isValid(String name, ConstraintValidatorContext context) {
        if (name == null) {
            return !required || Violations.reject(context, field + " is required.");
        }
        if (!name.matches(NAME_PATTERN)) {
            return Violations.reject(context, field + " must contain only letters.");
        }
        return true;
    }
}
