package gym.dto.request;

import gym.service.validation.EnsureNewPassword;
import gym.service.validation.PasswordPolicy;
import jakarta.validation.constraints.NotBlank;

@EnsureNewPassword
public record ChangePassword(
        @NotBlank(message = "Current password must not be blank.") String currentPassword,
        @NotBlank(message = "Password must not be blank.") @PasswordPolicy String newPassword) {
}
