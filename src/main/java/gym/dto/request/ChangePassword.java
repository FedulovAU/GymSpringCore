package gym.dto.request;

import gym.service.validation.PasswordLength;
import jakarta.validation.constraints.NotBlank;

public record ChangePassword(
        long userId,
        @NotBlank(message = "Password must not be blank.") @PasswordLength String newPassword) {
}
