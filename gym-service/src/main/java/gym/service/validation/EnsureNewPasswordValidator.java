package gym.service.validation;

import gym.dto.request.ChangePassword;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EnsureNewPasswordValidator implements ConstraintValidator<EnsureNewPassword, ChangePassword> {

    @Override
    public boolean isValid(ChangePassword request, ConstraintValidatorContext context) {
        return request.newPassword() == null || !request.newPassword().equals(request.currentPassword());
    }
}
