package gym.dto.request;

import gym.configuration.openapi.ApiDescriptions;
import gym.service.validation.EnsureNewPassword;
import gym.service.validation.PasswordPolicy;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@EnsureNewPassword
public record ChangePassword(
        @Schema(description = ApiDescriptions.CURRENT_PASSWORD, example = "Secret123!")
        @NotBlank(message = "Current password must not be blank.")
        String currentPassword,

        @Schema(description = ApiDescriptions.NEW_PASSWORD, example = "NewSecret123!")
        @NotBlank(message = "Password must not be blank.")
        @PasswordPolicy
        String newPassword) {
}
