package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinTraineeAgeValidatorTest {

    private static final ValidationConfigurationProperties PROPERTIES =
            new ValidationConfigurationProperties(15, 15, 5, 10, 64);
    private static final String MESSAGE = "Trainee must be at least 5 years old.";

    @Mock
    private ConstraintValidatorContext context;
    @Mock
    private ConstraintViolationBuilder builder;

    private MinTraineeAgeValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MinTraineeAgeValidator(PROPERTIES);
    }

    @Test
    void isValid_olderThanMinAge_returnsTrue() {
        var dateOfBirth = LocalDate.now().minusYears(5).minusDays(1);

        assertTrue(validator.isValid(dateOfBirth, context));
        verifyNoInteractions(context);
    }

    @Test
    void isValid_youngerThanMinAge_rejectsWithMinAgeMessage() {
        when(context.buildConstraintViolationWithTemplate(MESSAGE)).thenReturn(builder);
        var dateOfBirth = LocalDate.now().minusYears(5).plusDays(1);

        assertFalse(validator.isValid(dateOfBirth, context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(MESSAGE);
        verify(builder).addConstraintViolation();
    }
}
