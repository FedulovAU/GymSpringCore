package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

public class PasswordPolicyValidator implements ConstraintValidator<PasswordPolicy, String> {
    private static final String COMPOSITION_MESSAGE =
            "Password must contain an uppercase letter, a lowercase letter, a digit and a special character.";
    private static final int BCRYPT_MAX_BYTES = 72;

    private final ValidationConfigurationProperties properties;

    public PasswordPolicyValidator(ValidationConfigurationProperties properties) {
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
        int maxLength = properties.passwordMaxLength();
        if (password.length() > maxLength) {
            var message = "Password must be at most " + maxLength + " characters long.";
            return Violations.reject(context, message);
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            var message = "Password must be at most " + BCRYPT_MAX_BYTES + " bytes long in UTF-8.";
            return Violations.reject(context, message);
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars()
                .anyMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c));
        if (!(hasUpper && hasLower && hasDigit && hasSpecial)) {
            return Violations.reject(context, COMPOSITION_MESSAGE);
        }
        return true;
    }
}
