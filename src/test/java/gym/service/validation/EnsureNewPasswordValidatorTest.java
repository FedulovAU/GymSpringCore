package gym.service.validation;

import gym.dto.request.ChangePassword;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnsureNewPasswordValidatorTest {

    private static final String OLD_PASSWORD = "oldPassword1!";

    private final EnsureNewPasswordValidator validator = new EnsureNewPasswordValidator();

    @Test
    void isValid_differentPassword_returnsTrue() {
        assertTrue(validator.isValid(new ChangePassword(OLD_PASSWORD, "newPassword1!"), null));
    }

    @Test
    void isValid_samePassword_returnsFalse() {
        assertFalse(validator.isValid(new ChangePassword(OLD_PASSWORD, OLD_PASSWORD), null));
    }
}
