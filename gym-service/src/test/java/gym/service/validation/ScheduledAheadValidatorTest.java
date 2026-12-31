package gym.service.validation;

import gym.configuration.ValidationConfigurationProperties;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduledAheadValidatorTest {

    private static final ValidationConfigurationProperties PROPERTIES =
            new ValidationConfigurationProperties(15, 15, 5, 10, 64);
    private static final String MESSAGE =
            "Training date cannot be scheduled in the past or within 15 minutes from now.";

    @Mock
    private ConstraintValidatorContext context;
    @Mock
    private ConstraintViolationBuilder builder;

    private ScheduledAheadValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ScheduledAheadValidator(PROPERTIES);
    }

    @Test
    void isValid_afterScheduleGap_returnsTrue() {
        var trainingDate = LocalDateTime.now().plusHours(1);

        assertTrue(validator.isValid(trainingDate, context));
        verifyNoInteractions(context);
    }

    @Test
    void isValid_withinScheduleGap_rejectsWithGapMessage() {
        when(context.buildConstraintViolationWithTemplate(MESSAGE)).thenReturn(builder);
        var trainingDate = LocalDateTime.now().plusMinutes(5);

        assertFalse(validator.isValid(trainingDate, context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(MESSAGE);
        verify(builder).addConstraintViolation();
    }
}
