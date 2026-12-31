package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

public class ScheduledAheadValidator implements ConstraintValidator<ScheduledAhead, LocalDateTime> {
    private final ValidationConfigurationProperties properties;

    public ScheduledAheadValidator(ValidationConfigurationProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isValid(LocalDateTime trainingDate, ConstraintValidatorContext context) {
        int gapMinutes = properties.scheduleGapMinutesMin();
        var earliestDate = LocalDateTime.now().plusMinutes(gapMinutes);
        if (trainingDate == null || !trainingDate.isBefore(earliestDate)) {
            return true;
        }
        var message = "Training date cannot be scheduled in the past or within "
                + gapMinutes + " minutes from now.";
        return Violations.reject(context, message);
    }
}
