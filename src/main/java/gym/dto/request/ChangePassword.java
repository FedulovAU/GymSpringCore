package gym.dto.request;

import gym.service.validation.EnsureNewPassword;
import gym.service.validation.PasswordPolicy;
import jakarta.validation.constraints.NotBlank;

public record ChangePassword(
        @NotBlank(message = "Password must not be blank.")
        @PasswordPolicy
        @EnsureNewPassword
        String newPassword) {
}
