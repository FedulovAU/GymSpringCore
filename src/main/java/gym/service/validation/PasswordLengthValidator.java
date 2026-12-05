package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordLengthValidator implements ConstraintValidator<PasswordLength, String> {
    private final ValidationConfigurationProperties properties;

    public PasswordLengthValidator(ValidationConfigurationProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        int minLength = properties.passwordMinLength();
        if (password == null || password.length() >= minLength) {
            return true;
        }
        var message = "Password must be at least " + minLength + " characters long.";
        return Violations.reject(context, message);
    }
}
