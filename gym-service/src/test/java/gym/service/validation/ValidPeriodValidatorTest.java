package gym.service.validation;

import gym.dto.request.Period;
import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ValidPeriodValidatorTest {

    private static final LocalDate DATE = LocalDate.of(2026, 5, 17);

    @Mock
    private ConstraintValidatorContext context;

    private ValidPeriodValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ValidPeriodValidator();
    }

    @Test
    void isValid_sameFromAndToDate_returnsTrue() {
        var period = new TestPeriod(DATE, DATE);

        assertTrue(validator.isValid(period, context));
        verifyNoInteractions(context);
    }

    @Test
    void isValid_fromDateAfterToDate_returnsFalse() {
        var period = new TestPeriod(DATE, DATE.minusDays(1));

        assertFalse(validator.isValid(period, context));
        verifyNoInteractions(context);
    }

    private record TestPeriod(LocalDate fromDate, LocalDate toDate) implements Period {
    }
}
