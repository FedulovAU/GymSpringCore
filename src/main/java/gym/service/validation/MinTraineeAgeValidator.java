package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;

public class MinTraineeAgeValidator implements ConstraintValidator<MinTraineeAge, LocalDate> {
    private final ValidationConfigurationProperties properties;

    public MinTraineeAgeValidator(ValidationConfigurationProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isValid(LocalDate dateOfBirth, ConstraintValidatorContext context) {
        int minAge = properties.minTraineeAge();
        if (dateOfBirth == null || !dateOfBirth.isAfter(LocalDate.now().minusYears(minAge))) {
            return true;
        }
        var message = "Trainee must be at least " + minAge + " years old.";
        return Violations.reject(context, message);
    }
}
