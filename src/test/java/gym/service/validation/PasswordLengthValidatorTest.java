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
class PasswordLengthValidatorTest {

    private static final ValidationConfigurationProperties PROPERTIES =
            new ValidationConfigurationProperties(15, 15, 5, 10);
    private static final String TOO_SHORT_MESSAGE = "Password must be at least 10 characters long.";
    private static final String SYMBOLS_MESSAGE = "Password must contain only Latin letters and digits.";

    @Mock
    private ConstraintValidatorContext context;
    @Mock
    private ConstraintViolationBuilder builder;

    private PasswordLengthValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PasswordLengthValidator(PROPERTIES);
    }

    @Test
    void isValid_minLengthLettersAndDigits_returnsTrue() {
        assertTrue(validator.isValid("password12", context));
        verifyNoInteractions(context);
    }

    @Test
    void isValid_tooShort_rejectsWithMinLengthMessage() {
        when(context.buildConstraintViolationWithTemplate(TOO_SHORT_MESSAGE)).thenReturn(builder);

        assertFalse(validator.isValid("password1", context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(TOO_SHORT_MESSAGE);
        verify(builder).addConstraintViolation();
    }

    @Test
    void isValid_disallowedSymbols_rejectsWithAllowedSymbolsMessage() {
        when(context.buildConstraintViolationWithTemplate(SYMBOLS_MESSAGE)).thenReturn(builder);

        assertFalse(validator.isValid("newPassword_1!", context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(SYMBOLS_MESSAGE);
        verify(builder).addConstraintViolation();
    }
}
