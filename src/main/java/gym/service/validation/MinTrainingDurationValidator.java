package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class MinTrainingDurationValidator implements ConstraintValidator<MinTrainingDuration, Integer> {
    private final ValidationConfigurationProperties properties;

    public MinTrainingDurationValidator(ValidationConfigurationProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isValid(Integer durationMinutes, ConstraintValidatorContext context) {
        int minDuration = properties.trainingDurationMinutesMin();
        if (durationMinutes == null || durationMinutes >= minDuration) {
            return true;
        }
        var message = "Training duration must be at least " + minDuration + " minutes.";
        return Violations.reject(context, message);
    }
}
