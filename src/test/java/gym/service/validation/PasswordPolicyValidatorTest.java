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
class PasswordPolicyValidatorTest {

    private static final ValidationConfigurationProperties PROPERTIES =
            new ValidationConfigurationProperties(15, 15, 5, 10, 64);
    private static final String TOO_SHORT_MESSAGE = "Password must be at least 10 characters long.";
    private static final String TOO_LONG_MESSAGE = "Password must be at most 64 characters long.";
    private static final String TOO_MANY_BYTES_MESSAGE = "Password must be at most 72 bytes long in UTF-8.";
    private static final String COMPOSITION_MESSAGE =
            "Password must contain an uppercase letter, a lowercase letter, a digit and a special character.";

    @Mock
    private ConstraintValidatorContext context;
    @Mock
    private ConstraintViolationBuilder builder;

    private PasswordPolicyValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PasswordPolicyValidator(PROPERTIES);
    }

    @Test
    void isValid_allCharacterGroups_returnsTrue() {
        assertTrue(validator.isValid("Password1!", context));
        verifyNoInteractions(context);
    }

    @Test
    void isValid_tooShort_rejectsWithMinLengthMessage() {
        when(context.buildConstraintViolationWithTemplate(TOO_SHORT_MESSAGE)).thenReturn(builder);

        assertFalse(validator.isValid("Passw0rd!", context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(TOO_SHORT_MESSAGE);
        verify(builder).addConstraintViolation();
    }

    @Test
    void isValid_tooLong_rejectsWithMaxLengthMessage() {
        when(context.buildConstraintViolationWithTemplate(TOO_LONG_MESSAGE)).thenReturn(builder);

        assertFalse(validator.isValid("Password1!".repeat(7), context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(TOO_LONG_MESSAGE);
        verify(builder).addConstraintViolation();
    }

    @Test
    void isValid_tooManyBytes_rejectsWithMaxBytesMessage() {
        when(context.buildConstraintViolationWithTemplate(TOO_MANY_BYTES_MESSAGE)).thenReturn(builder);

        assertFalse(validator.isValid("Password1!" + "\u044f".repeat(40), context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(TOO_MANY_BYTES_MESSAGE);
        verify(builder).addConstraintViolation();
    }

    @Test
    void isValid_noSpecialCharacter_rejectsWithCompositionMessage() {
        when(context.buildConstraintViolationWithTemplate(COMPOSITION_MESSAGE)).thenReturn(builder);

        assertFalse(validator.isValid("Password12", context));
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(COMPOSITION_MESSAGE);
        verify(builder).addConstraintViolation();
    }
}
