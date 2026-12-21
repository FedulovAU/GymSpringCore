package gym.dto.request;

import gym.configuration.openapi.ApiDescriptions;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record Credentials(
        @Schema(description = ApiDescriptions.USERNAME, example = "John_Smith")
        @NotBlank(message = "Username must not be blank.")
        String username,

        @Schema(description = ApiDescriptions.PASSWORD, example = "Secret123!")
        @NotBlank(message = "Password must not be blank.")
        String password) {
}
