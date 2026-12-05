package gym.service.validation;

import gym.dto.request.Period;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidPeriodValidator implements ConstraintValidator<ValidPeriod, Period> {

    @Override
    public boolean isValid(Period period, ConstraintValidatorContext context) {
        if (period.fromDate() == null || period.toDate() == null) {
            return true;
        }
        return !period.fromDate().isAfter(period.toDate());
    }
}
