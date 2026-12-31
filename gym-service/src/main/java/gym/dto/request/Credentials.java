package gym.dto.request;

import gym.configuration.openapi.description.RequestDescriptions;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record Credentials(
        @Schema(description = RequestDescriptions.USERNAME, example = "John_Smith")
        @NotBlank(message = "Username must not be blank.")
        String username,

        @Schema(description = RequestDescriptions.PASSWORD, example = "Secret123!")
        @NotBlank(message = "Password must not be blank.")
        String password) {
}
