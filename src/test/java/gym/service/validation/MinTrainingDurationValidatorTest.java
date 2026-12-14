package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinTrainingDurationValidatorTest {

    private static final ValidationConfigurationProperties PROPERTIES =
            new ValidationConfigurationProperties(15, 15, 5, 10, 64);
    private static final String MESSAGE = "Training duration must be at least 15 minutes.";

    @Mock
    private ConstraintValidatorContext context;
    @Mock
    private ConstraintViolationBuilder builder;

    private MinTrainingDurationValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MinTrainingDurationValidator(PROPERTIES);
    }

    @Test
    void isValid_exactlyMinDuration_returnsTrue() {
        assertTrue(validator.isValid(15, context));
        verifyNoInteractions(context);
    }

    @Test
    void isValid_belowMinDuration_rejectsWithMinDurationMessage() {
        when(context.buildConstraintViolationWithTemplate(MESSAGE)).thenReturn(builder);

        assertFalse(validator.isValid(14, context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(MESSAGE);
        verify(builder).addConstraintViolation();
    }
}
