package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import gym.service.helper.PasswordGenerator;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordLengthValidator implements ConstraintValidator<PasswordLength, String> {
    private final ValidationConfigurationProperties properties;

    public PasswordLengthValidator(ValidationConfigurationProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return true;
        }
        int minLength = properties.passwordMinLength();
        if (password.length() < minLength) {
            var message = "Password must be at least " + minLength + " characters long.";
            return Violations.reject(context, message);
        }
        boolean allAllowed = password.chars().allMatch(c -> PasswordGenerator.ALPHABET.indexOf(c) >= 0);
        if (!allAllowed) {
            return Violations.reject(context, "Password must contain only Latin letters and digits.");
        }
        return true;
    }
}
