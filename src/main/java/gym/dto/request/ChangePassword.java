package gym.dto.request;

import gym.service.validation.EnsureNewPassword;
import gym.service.validation.PasswordLength;
import jakarta.validation.constraints.NotBlank;

public record ChangePassword(
        @NotBlank(message = "Password must not be blank.")
        @PasswordLength
        @EnsureNewPassword
        String newPassword) {
}
