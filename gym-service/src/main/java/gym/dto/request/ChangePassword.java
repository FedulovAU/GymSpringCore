package gym.dto.request;

import gym.configuration.openapi.description.RequestDescriptions;
import gym.service.validation.EnsureNewPassword;
import gym.service.validation.PasswordPolicy;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@EnsureNewPassword
public record ChangePassword(
        @Schema(description = "User's current password.", example = "Secret123!")
        @NotBlank(message = "Current password must not be blank.")
        String currentPassword,

        @Schema(description = RequestDescriptions.PASSWORD + " Must be different from the old one.",
                example = "NewSecret123!")
        @NotBlank(message = "Password must not be blank.")
        @PasswordPolicy
        String newPassword) {
}
